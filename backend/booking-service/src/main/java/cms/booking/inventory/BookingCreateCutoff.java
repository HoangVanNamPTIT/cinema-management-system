package cms.booking.inventory;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class BookingCreateCutoff {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final NamedParameterJdbcTemplate named;

    BookingCreateCutoff(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
        this.named = new NamedParameterJdbcTemplate(jdbc);
    }

    // Called only with immutable, authenticated Cinema admission evidence. A null result leaves
    // the operation undecided; the caller must not interpret it as accepted or rejected.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    Terminal rejectIfPastCutoff(Admission command) {
        return decide(command, false, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    Terminal allocate(Admission command) {
        return decide(command, true, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    Terminal abort(Admission command) {
        return decide(command, false, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    Terminal reconcileInsertRace(Admission command) {
        lock(command.showtimeId());
        var terminal = existing(command, context(command));
        if (terminal == null) {
            throw new Conflict("BK_COORDINATION_BLOCK_CONFLICT");
        }
        return terminal;
    }

    private Terminal decide(Admission command, boolean allocate, boolean abort) {
        String context = context(command);
        var control = lock(command.showtimeId());
        var terminal = existing(command, context);
        if (terminal != null) {
            return terminal;
        }
        return decideNew(command, allocate, abort, context, control);
    }

    private Terminal existing(Admission command, String context) {
        var previous = jdbc.query("""
                SELECT showtime_id,operation_type,schedule_version,fencing_token,operation_state,operation_context,terminal_result
                FROM booking_coordination_operations WHERE operation_id=? FOR UPDATE
                """, (row, index) -> new Ledger(row.getLong(1), row.getString(2), row.getLong(3),
                row.getLong(4), row.getString(5), json.readTree(row.getString(6)), row.getString(7)),
                command.operationId().toString());
        if (!previous.isEmpty()) {
            var stored = previous.getFirst();
            if (stored.showtimeId() != command.showtimeId() || !"CREATE_BOOKING".equals(stored.type())
                    || stored.version() != command.version() || stored.fence() != command.fence()
                    || !stored.context().equals(json.readTree(context))) {
                throw new Conflict("BK_COORDINATION_CONTEXT_MISMATCH");
            }
            if (stored.result() != null) {
                return new Terminal(stored.state(), json.readTree(stored.result()));
            }
            throw new Conflict("BK_COORDINATION_INVALID_STATE");
        }

        return null;
    }

    private Terminal decideNew(Admission command, boolean allocate, boolean abort, String context, Control control) {
        boolean controlAbsent = control == null;
        if (controlAbsent) {
            if (!abort && beforeCutoff(clock(), command.start())) {
                return null;
            }
            jdbc.update("""
                    INSERT INTO showtime_booking_controls (showtime_id,schedule_version,created_at,updated_at)
                    VALUES (?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, command.showtimeId(), command.version());
            control = lock(command.showtimeId());
        }
        if (command.fence() < control.watermark()) {
            throw new Conflict("BK_STALE_FENCING_TOKEN");
        }
        if (command.fence() == control.watermark()) {
            throw new Conflict("BK_COORDINATION_BLOCK_CONFLICT");
        }
        if (!"OPEN".equals(control.state())) {
            throw new Conflict(abort ? "BK_COORDINATION_ABORT_NOT_ALLOWED" : "BK_COORDINATION_BLOCK_CONFLICT");
        }
        if (control.version() != command.version() || (control.start() != null && !control.start().equals(command.start()))) {
            throw new Conflict("BK_COORDINATION_CONTEXT_MISMATCH");
        }

        List<Seat> seats = allocate && control.initialized() ? named.query("""
                SELECT id,physical_seat_id,seat_code,`row_number`,column_number,status
                FROM showtime_seats WHERE showtime_id=:showtime AND id IN (:ids) ORDER BY id FOR UPDATE
                """, Map.of("showtime", command.showtimeId(), "ids", command.seats()),
                (row, index) -> new Seat(row.getLong(1), row.getLong(2), row.getString(3),
                        row.getInt(4), row.getInt(5), row.getString(6))) : List.of();
        // Sample the database clock after the final seat and control locks.
        LocalDateTime decisionTime = clock();
        String outcome = abort ? "ABORTED" : "REJECTED";
        String error = "BK_SHOWTIME_NOT_ELIGIBLE";
        Long orderId = null;
        if (!abort && beforeCutoff(decisionTime, command.start())) {
            if (controlAbsent) {
                throw new Conflict("BK_COORDINATION_INVALID_STATE");
            }
            if (!allocate) {
                return null;
            }
            if (!control.initialized()) {
                throw new Conflict("BK_COORDINATION_INVALID_STATE");
            }
            if (seats.size() != command.seats().size()) {
                error = "BK_SEAT_NOT_IN_SHOWTIME";
            } else if (seats.stream().anyMatch(seat -> !"AVAILABLE".equals(seat.status()))) {
                error = "BK_SEAT_UNAVAILABLE";
            } else {
                orderId = hold(command, seats, decisionTime);
                outcome = "COMPLETED";
            }
        }
        String result = json.writeValueAsString(abort ? Map.of("resultType", "ABORTED", "reasonCode", "CO_SAFE_ABORTED")
                : orderId == null
                ? Map.of("resultType", "REJECTED", "errorCode", error)
                : Map.of("resultType", "BOOKING_CREATED", "orderId", orderId));
        jdbc.update("""
                INSERT INTO booking_coordination_operations
                    (operation_id,showtime_id,operation_type,schedule_version,fencing_token,operation_state,
                     operation_context,terminal_result,created_at,updated_at,completed_at)
                VALUES (?,?,'CREATE_BOOKING',?,?,?,?,?,?,?,?)
                """, command.operationId().toString(), command.showtimeId(), command.version(), command.fence(),
                outcome, context, result, decisionTime, decisionTime, decisionTime);
        jdbc.update("""
                UPDATE showtime_booking_controls SET highest_fencing_token=?,updated_at=? WHERE showtime_id=?
                """, command.fence(), decisionTime, command.showtimeId());
        return new Terminal(outcome, json.readTree(result));
    }

    private long hold(Admission command, List<Seat> seats, LocalDateTime now) {
        jdbc.update("""
                INSERT INTO booking_orders (user_id,showtime_id,schedule_version,creation_operation_id,
                    seat_count,unit_price,total_amount,movie_id,movie_title,room_id,room_name,showtime_start,showtime_end,
                    created_at,expires_at,updated_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """, command.userId(),command.showtimeId(),command.version(),command.operationId().toString(),
                seats.size(),command.price(),Math.multiplyExact(command.price(),seats.size()),command.movieId(),
                command.movieTitle(),command.roomId(),command.roomName(),command.start(),command.end(),
                now,now.plusSeconds(300),now);
        long orderId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        for (var seat : seats) {
            jdbc.update("""
                    INSERT INTO booking_items (order_id,showtime_id,showtime_seat_id,physical_seat_id,
                        seat_code,`row_number`,column_number) VALUES (?,?,?,?,?,?,?)
                    """, orderId,command.showtimeId(),seat.id(),seat.physical(),seat.code(),seat.row(),seat.column());
            if (jdbc.update("""
                    UPDATE showtime_seats SET status='HELD',current_order_id=?,updated_at=?
                    WHERE id=? AND status='AVAILABLE'
                    """, orderId,now,seat.id()) != 1) {
                throw new IllegalStateException("Locked seat changed unexpectedly");
            }
        }
        return orderId;
    }

    private String context(Admission command) {
        return json.writeValueAsString(Map.of("businessContext", Map.of("userId",command.userId(),
                "showtimeSeatIds",command.seats(),"scheduleSnapshot",Map.of("movieId",command.movieId(),
                        "movieTitle",command.movieTitle(),"roomId",command.roomId(),"roomName",command.roomName(),
                        "startTime",command.start().toInstant(ZoneOffset.UTC).toString(),
                        "endTime",command.end().toInstant(ZoneOffset.UTC).toString(),"ticketPrice",command.price()))));
    }

    static boolean beforeCutoff(LocalDateTime decisionTime, LocalDateTime start) {
        return decisionTime.isBefore(start.minusSeconds(300));
    }

    private LocalDateTime clock() {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private Control lock(long showtimeId) {
        return jdbc.query("""
                SELECT schedule_version,highest_fencing_token,control_state,start_time,inventory_initialized
                FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, (row, index) -> new Control(row.getLong(1),row.getLong(2),row.getString(3),
                row.getObject(4,LocalDateTime.class),row.getBoolean(5)),showtimeId).stream().findFirst().orElse(null);
    }

    record Admission(UUID operationId, long showtimeId, long version, long fence, long userId,
                     List<Long> seats, long movieId, String movieTitle, long roomId, String roomName,
                     LocalDateTime start, LocalDateTime end, long price) {
        Admission {
            if (operationId == null || showtimeId < 1 || version < 1 || fence < 1 || userId < 1
                    || movieId < 1 || roomId < 1 || price < 1 || price > 10_000_000
                    || movieTitle == null || movieTitle.isBlank() || movieTitle.codePointCount(0, movieTitle.length()) > 255
                    || roomName == null || roomName.isBlank() || roomName.codePointCount(0, roomName.length()) > 100
                    || start == null || end == null || !end.isAfter(start) || start.getNano() % 1000 != 0
                    || end.getNano() % 1000 != 0 || seats == null || seats.isEmpty() || seats.size() > 6
                    || seats.stream().anyMatch(seat -> seat == null || seat < 1)
                    || seats.stream().distinct().count() != seats.size()) {
                throw new IllegalArgumentException("Invalid immutable Cinema CREATE context");
            }
            seats = seats.stream().sorted().toList();
        }
    }
    record Terminal(String state, JsonNode result) {}
    private record Control(long version, long watermark, String state, LocalDateTime start, boolean initialized) {}
    private record Seat(long id, long physical, String code, int row, int column, String status) {}
    private record Ledger(long showtimeId, String type, long version, long fence, String state, JsonNode context,
                          String result) {}
    static final class Conflict extends RuntimeException {
        Conflict(String message) {
            super(message);
        }
    }
}
