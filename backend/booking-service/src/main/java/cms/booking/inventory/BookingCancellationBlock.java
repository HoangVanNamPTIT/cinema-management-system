package cms.booking.inventory;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Map;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class BookingCancellationBlock {
    private static final String TYPE = "CANCEL_SHOWTIME";
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final CreateDatabaseDeadline transactions;

    BookingCancellationBlock(JdbcTemplate jdbc, JsonMapper json, CreateDatabaseDeadline transactions) {
        this.jdbc = jdbc;
        this.json = json;
        this.transactions = transactions;
    }

    BookingCoordinationStatus.Status establish(Command command, long deadline) {
        try {
            return transactions.execute(deadline, () -> establishLocked(command));
        } catch (DuplicateKeyException race) {
            return transactions.execute(deadline, () -> {
                var stored = existing(command, lock(command.showtime()));
                if (stored == null) {
                    throw conflict("BK_COORDINATION_BLOCK_CONFLICT");
                }
                return stored;
            });
        }
    }

    Processing process(Identity identity, long deadline) {
        return transactions.execute(deadline, () -> {
            var stored = blocked(identity);
            if ("COMPLETED".equals(stored.operationState())) {
                return new Processing(identity.id(), stored.operationState(), 0, 0);
            }
            var orders = jdbc.query("""
                    SELECT id,seat_count FROM booking_orders
                    WHERE showtime_id=? AND status='PENDING_PAYMENT'
                      AND NOT EXISTS (SELECT 1 FROM payment_attempts WHERE reserved_order_key=booking_orders.id)
                    ORDER BY id LIMIT 20 FOR UPDATE
                    """, (row, index) -> new Order(row.getLong(1), row.getInt(2)), identity.showtime());
            if (!orders.isEmpty()) {
                var named = new NamedParameterJdbcTemplate(jdbc);
                var ids = orders.stream().map(Order::id).toList();
                var seats = named.query("""
                        SELECT i.order_id,s.id,s.status,s.current_order_id
                        FROM booking_items i JOIN showtime_seats s ON s.id=i.showtime_seat_id AND s.showtime_id=i.showtime_id
                        WHERE i.order_id IN (:ids) AND i.showtime_id=:showtime ORDER BY s.id FOR UPDATE
                        """, Map.of("ids", ids, "showtime", identity.showtime()),
                        (row, index) -> new Seat(row.getLong(1), row.getLong(2), row.getString(3),
                                row.getObject(4, Long.class)));
                for (var order : orders) {
                    long held = seats.stream().filter(seat -> seat.order() == order.id()
                            && "HELD".equals(seat.status()) && Long.valueOf(order.id()).equals(seat.owner())).count();
                    if (held != order.seats()) {
                        throw new IllegalStateException("Cancellation inventory inconsistent");
                    }
                }
                if (seats.size() != orders.stream().mapToInt(Order::seats).sum()) {
                    throw new IllegalStateException("Cancellation inventory count inconsistent");
                }
                var now = clock();
                for (var seat : seats) {
                    jdbc.update("UPDATE showtime_seats SET status='AVAILABLE',current_order_id=NULL,updated_at=? WHERE id=?",
                            now, seat.id());
                }
                for (var order : orders) {
                    jdbc.update("""
                            UPDATE booking_orders SET status='CANCELLED',cancellation_reason='SHOWTIME_CANCELLED',
                                cancelled_at=?,updated_at=? WHERE id=?
                            """, now, now, order.id());
                }
            }
            return new Processing(identity.id(), stored.operationState(), orders.size(), remaining(identity.showtime()));
        });
    }

    BookingCoordinationStatus.Status complete(Identity identity, long deadline) {
        return transactions.execute(deadline, () -> {
            var stored = blocked(identity);
            if ("COMPLETED".equals(stored.operationState())) {
                return stored;
            }
            if (remaining(identity.showtime()) != 0) {
                throw conflict("BK_COORDINATION_INVALID_STATE");
            }
            var now = clock();
            var result = json.createObjectNode().put("resultType", "SHOWTIME_CANCELLED");
            jdbc.update("""
                    UPDATE showtime_booking_controls SET control_state='CANCELLED',active_operation_id=NULL,
                        cancellation_finalized_at=?,updated_at=? WHERE showtime_id=?
                    """, now, now, identity.showtime());
            jdbc.update("""
                    UPDATE booking_coordination_operations SET operation_state='COMPLETED',terminal_result=?,
                        completed_at=?,updated_at=? WHERE operation_id=?
                    """, result.toString(), now, now, identity.id().toString());
            return new BookingCoordinationStatus.Status(stored.operationId(), stored.scheduleVersion(),
                    stored.fencingToken(), stored.showtimeId(), TYPE, "COMPLETED", stored.blockedAt(), result);
        });
    }

    private BookingCoordinationStatus.Status blocked(Identity identity) {
        var control = lock(identity.showtime());
        var start = jdbc.query("""
                SELECT JSON_UNQUOTE(JSON_EXTRACT(operation_context,'$.startTime'))
                FROM booking_coordination_operations WHERE operation_id=?
                """, (row, index) -> row.getString(1), identity.id().toString());
        if (start.isEmpty()) {
            throw conflict("BK_COORDINATION_OPERATION_NOT_FOUND");
        }
        if (start.getFirst() == null) {
            throw conflict("BK_COORDINATION_CONTEXT_MISMATCH");
        }
        var command = new Command(identity.id(), identity.showtime(), identity.version(), identity.fence(),
                LocalDateTime.ofInstant(java.time.Instant.parse(start.getFirst()), ZoneOffset.UTC));
        var prior = existing(command, control);
        if (!"BLOCK_ESTABLISHED".equals(prior.operationState()) && !"COMPLETED".equals(prior.operationState())) {
            throw conflict("BK_COORDINATION_INVALID_STATE");
        }
        return prior;
    }

    private long remaining(long showtime) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM booking_orders WHERE showtime_id=? AND status='PENDING_PAYMENT'
                    AND NOT EXISTS (SELECT 1 FROM payment_attempts WHERE reserved_order_key=booking_orders.id)
                """, Long.class, showtime);
    }

    private LocalDateTime clock() {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private BookingCoordinationStatus.Status establishLocked(Command command) {
        var control = lock(command.showtime());
        var previous = existing(command, control);
        if (previous != null) {
            return previous;
        }
        if (control == null) {
            jdbc.update("""
                    INSERT INTO showtime_booking_controls(showtime_id,schedule_version,created_at,updated_at)
                    VALUES (?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, command.showtime(), command.version());
            control = lock(command.showtime());
        }
        if (command.fence() < control.fence()) {
            throw conflict("BK_STALE_FENCING_TOKEN");
        }
        if (command.fence() == control.fence() || !"OPEN".equals(control.state())) {
            throw conflict("BK_COORDINATION_BLOCK_CONFLICT");
        }
        if (command.version() != control.version()
                || (control.start() != null && !control.start().equals(command.start()))) {
            throw conflict("BK_COORDINATION_CONTEXT_MISMATCH");
        }
        var now = clock();
        boolean block = now.isBefore(command.start());
        String id = command.id().toString();
        String state = block ? "BLOCK_ESTABLISHED" : "REJECTED";
        JsonNode result = block ? null : json.createObjectNode().put("resultType", "REJECTED")
                .put("errorCode", "BK_CANCELLATION_DEADLINE_EXCEEDED");
        if (block) {
            jdbc.update("""
                    UPDATE showtime_booking_controls SET control_state='CANCELLATION_BLOCKED',
                        highest_fencing_token=?,active_operation_id=?,cancellation_operation_id=?,
                        cancellation_blocked_at=?,updated_at=? WHERE showtime_id=?
                    """, command.fence(), id, id, now, now, command.showtime());
        } else {
            jdbc.update("""
                    UPDATE showtime_booking_controls SET highest_fencing_token=?,updated_at=? WHERE showtime_id=?
                    """, command.fence(), now, command.showtime());
        }
        jdbc.update("""
                INSERT INTO booking_coordination_operations(operation_id,showtime_id,operation_type,schedule_version,
                    fencing_token,operation_state,operation_context,terminal_result,blocked_at,created_at,updated_at,completed_at)
                VALUES (?,?,'CANCEL_SHOWTIME',?,?,?,?,?,?,?,?,?)
                """, id, command.showtime(), command.version(), command.fence(), state, context(command).toString(),
                result == null ? null : result.toString(), block ? now : null, now, now, block ? null : now);
        return status(command, state, block ? now : null, result);
    }

    private BookingCoordinationStatus.Status existing(Command command, Control control) {
        return jdbc.query("""
                SELECT showtime_id,operation_type,schedule_version,fencing_token,operation_context,operation_state,
                    blocked_at,terminal_result
                FROM booking_coordination_operations WHERE operation_id=? FOR UPDATE
                """, (row, index) -> {
                    if (row.getLong(1) != command.showtime() || !TYPE.equals(row.getString(2))
                            || row.getLong(3) != command.version() || row.getLong(4) != command.fence()
                            || !context(command).equals(json.readTree(row.getString(5)))) {
                        throw conflict("BK_COORDINATION_CONTEXT_MISMATCH");
                    }
                    String state = row.getString(6);
                    if (!java.util.Set.of("BLOCK_ESTABLISHED", "REJECTED", "COMPLETED").contains(state)) {
                        throw conflict("BK_COORDINATION_INVALID_STATE");
                    }
                    if ("BLOCK_ESTABLISHED".equals(state) && (control == null
                            || control.version() != command.version() || control.fence() != command.fence()
                            || !"CANCELLATION_BLOCKED".equals(control.state())
                            || !command.id().toString().equals(control.active()))) {
                        throw conflict("BK_COORDINATION_BLOCK_CONFLICT");
                    }
                    String result = row.getString(8);
                    return status(command, state, row.getObject(7, LocalDateTime.class),
                            result == null ? null : json.readTree(result));
                }, command.id().toString()).stream().findFirst().orElse(null);
    }

    private Control lock(long showtime) {
        return jdbc.query("""
                SELECT schedule_version,highest_fencing_token,control_state,start_time,active_operation_id
                FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, (row, index) -> new Control(row.getLong(1), row.getLong(2), row.getString(3),
                row.getObject(4, LocalDateTime.class), row.getString(5)), showtime).stream().findFirst().orElse(null);
    }

    private JsonNode context(Command command) {
        return json.createObjectNode().put("startTime", command.start().toInstant(ZoneOffset.UTC).toString());
    }

    private static BookingCoordinationStatus.Status status(Command command, String state, LocalDateTime blocked,
            JsonNode result) {
        return new BookingCoordinationStatus.Status(command.id().toString(), command.version(), command.fence(),
                command.showtime(), TYPE, state, blocked == null ? null : blocked.toInstant(ZoneOffset.UTC), result);
    }

    private static BookingCreateCutoff.Conflict conflict(String code) {
        return new BookingCreateCutoff.Conflict(code);
    }

    record Command(UUID id, long showtime, long version, long fence, LocalDateTime start) {
        Command {
            if (id == null || showtime < 1 || version < 1 || fence < 1 || start == null
                    || start.getNano() % 1000 != 0 || start.getYear() < 1000 || start.getYear() > 9999) {
                throw new IllegalArgumentException("Invalid cancellation context");
            }
        }
    }

    private record Control(long version, long fence, String state, LocalDateTime start, String active) {}
    record Identity(UUID id, long showtime, long version, long fence) {}
    record Processing(UUID operationId, String operationState, int processedOrderCount, long remainingCancellableOrders) {}
    private record Order(long id, int seats) {}
    private record Seat(long order, long id, String status, Long owner) {}
}
