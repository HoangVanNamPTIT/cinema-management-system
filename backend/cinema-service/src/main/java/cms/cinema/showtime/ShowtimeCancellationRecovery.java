package cms.cinema.showtime;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class ShowtimeCancellationRecovery {
    private static final String TYPE = "CANCEL_SHOWTIME";
    private static final String MATCHED = """
            FROM coordination_operations o JOIN showtimes s ON s.id=o.showtime_id
            WHERE o.operation_type='CANCEL_SHOWTIME' AND o.owner_service='CINEMA'
                AND o.operation_state IN ('IN_PROGRESS','BLOCK_ESTABLISHED','LOCAL_COMMITTED')
                AND s.guard_state='MUTATION_IN_PROGRESS' AND s.active_operation_id=o.id
                AND s.fencing_token=o.fencing_token
                AND s.schedule_version=o.schedule_version+(o.operation_state='LOCAL_COMMITTED')
            """;
    private static final String FIELDS = """
            SELECT o.id,o.showtime_id,o.schedule_version,o.fencing_token,o.operation_state,o.operation_context,
                o.booking_blocked_at,s.movie_id,s.room_id,s.status,s.start_time
            """;
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final CreateDatabaseDeadline database;
    private final BookingCoordinationTransport transport;
    private final BookingCreateRemote breaker;
    private final String origin;

    ShowtimeCancellationRecovery(JdbcTemplate jdbc, JsonMapper json, CreateDatabaseDeadline database,
            BookingCoordinationTransport transport, BookingCreateRemote breaker,
            @Value("${CMS_CINEMA_BOOKING_URL:}") String origin) {
        this.jdbc = jdbc;
        this.json = json;
        this.database = database;
        this.transport = transport;
        this.breaker = breaker;
        this.origin = origin;
    }

    @Scheduled(fixedDelay = 5000)
    void recover() {
        if (origin.isBlank()) {
            return;
        }
        long deadline = BookingCoordinationTransport.workflowDeadline();
        var due = database.execute(deadline, () -> jdbc.query(FIELDS + MATCHED
                + " AND o.next_recovery_at<=UTC_TIMESTAMP(6) ORDER BY o.next_recovery_at,o.id LIMIT 10", this::pending));
        for (var item : due) {
            if (deadline - System.nanoTime() <= 100_000_000) {
                return;
            }
            try {
                advance(item, deadline);
            } catch (DataAccessException | TransactionException blocked) {
                // Keep the durable guard and retry a later bounded cycle.
            }
            if (deadline - System.nanoTime() > 100_000_000) {
                defer(item, deadline);
            }
        }
    }

    private void advance(Pending item, long deadline) {
        if ("BLOCK_ESTABLISHED".equals(item.state())) {
            commit(item, deadline);
            return;
        }
        URI target = URI.create(origin);
        var observed = breaker.cancellationCall(() -> transport.query(target, item.id(), UUID.randomUUID(), deadline),
                reply -> operationReply(item, reply));
        var decoded = decode(observed);
        if ("IN_PROGRESS".equals(item.state())) {
            if (observed.status() == 404) {
                var fresh = database.execute(deadline, () -> current(item.id(), false));
                if (!item.equals(fresh)) {
                    return;
                }
                var command = identity(item).put("startTime", item.start().toInstant(ZoneOffset.UTC).toString());
                observed = send(target, item, "cancellation-blocks", command.toString(), deadline);
                decoded = decode(observed);
            }
            applyAdmission(item, observed, deadline);
            return;
        }
        if (observed.status() != 200 || !matches(item, decoded) || item.blocked() == null
                || !item.blocked().equals(timestamp(decoded.path("blockedAt")))) {
            return;
        }
        if (completed(decoded)) {
            finish(item, "COMPLETED", decoded.path("result"), deadline);
        } else if ("BLOCK_ESTABLISHED".equals(decoded.path("operationState").asString())
                && decoded.path("result").isNull()) {
            String command = identity(item).toString();
            var progressReply = send(target, item, "cancellation-processing", command, deadline);
            var progress = decode(progressReply);
            if (progressReply.status() != 200 || progress == null
                    || !item.id().toString().equals(progress.path("operationId").asString())
                    || !"BLOCK_ESTABLISHED".equals(progress.path("operationState").asString())
                    || !progress.path("processedOrderCount").isIntegralNumber()
                    || progress.path("processedOrderCount").asInt() < 0 || progress.path("processedOrderCount").asInt() > 20
                    || !progress.path("remainingCancellableOrders").isIntegralNumber()
                    || !progress.path("remainingCancellableOrders").canConvertToLong()
                    || progress.path("remainingCancellableOrders").asLong() != 0) {
                return;
            }
            var completion = send(target, item, "cancellation-completion", command, deadline);
            var terminal = decode(completion);
            if (completion.status() == 200 && matches(item, terminal) && completed(terminal)
                    && item.blocked().equals(timestamp(terminal.path("blockedAt")))) {
                finish(item, "COMPLETED", terminal.path("result"), deadline);
            }
        }
    }

    boolean observePublic(UUID id, boolean firstDispatch, long deadline) {
        var item = database.execute(deadline, () -> current(id, false));
        if (item == null || origin.isBlank()) {
            return false;
        }
        if ("BLOCK_ESTABLISHED".equals(item.state())) {
            return item.blocked() != null && item.blocked().isBefore(item.start());
        }
        URI target = URI.create(origin);
        BookingCoordinationTransport.Reply reply;
        if (firstDispatch && "IN_PROGRESS".equals(item.state())) {
            var command = identity(item).put("startTime", item.start().toInstant(ZoneOffset.UTC).toString());
            reply = send(target, item, "cancellation-blocks", command.toString(), deadline);
        } else {
            reply = breaker.cancellationCall(() -> transport.query(target, id, UUID.randomUUID(), deadline),
                    result -> operationReply(item, result));
        }
        if ("IN_PROGRESS".equals(item.state())) {
            return applyAdmission(item, reply, deadline);
        }
        var body = decode(reply);
        if (reply.status() != 200 || !operationReply(item, reply)) {
            return false;
        }
        if (completed(body)) {
            finish(item, "COMPLETED", body.path("result"), deadline);
        }
        return true;
    }

    boolean configured() {
        return !origin.isBlank();
    }

    private boolean applyAdmission(Pending item, BookingCoordinationTransport.Reply reply, long deadline) {
        if (reply.status() != 200 || !operationReply(item, reply)) {
            return false;
        }
        var body = decode(reply);
        if ("BLOCK_ESTABLISHED".equals(body.path("operationState").asString())) {
            recordBlock(item, timestamp(body.path("blockedAt")), deadline);
            return true;
        }
        if ("REJECTED".equals(body.path("operationState").asString())) {
            finish(item, "REJECTED", body.path("result"), deadline);
            return true;
        }
        return false;
    }

    private BookingCoordinationTransport.Reply send(URI target, Pending item, String step, String command, long deadline) {
        return breaker.cancellationCall(() -> transport.mutation(target, item.showtime(), step, command, deadline),
                reply -> {
                    var body = decode(reply);
                    if (reply.status() == 200 && "cancellation-processing".equals(step)) {
                        return body != null && item.id().toString().equals(body.path("operationId").asString())
                                && java.util.Set.of("BLOCK_ESTABLISHED", "COMPLETED")
                                        .contains(body.path("operationState").asString())
                                && body.path("processedOrderCount").canConvertToInt()
                                && body.path("processedOrderCount").isIntegralNumber()
                                && body.path("processedOrderCount").asInt() >= 0
                                && body.path("processedOrderCount").asInt() <= 20
                                && body.path("remainingCancellableOrders").isIntegralNumber()
                                && body.path("remainingCancellableOrders").canConvertToLong()
                                && body.path("remainingCancellableOrders").asLong() >= 0;
                    }
                    return operationReply(item, reply);
                });
    }

    private boolean operationReply(Pending item, BookingCoordinationTransport.Reply reply) {
        var body = decode(reply);
        if (body == null) {
            return false;
        }
        if (reply.status() == 200) {
            if (!matches(item, body)) {
                return false;
            }
            var blocked = timestamp(body.path("blockedAt"));
            return switch (body.path("operationState").asString()) {
                case "BLOCK_ESTABLISHED" -> blocked != null && blocked.isBefore(item.start())
                        && body.path("result").isNull() && (item.blocked() == null || item.blocked().equals(blocked));
                case "COMPLETED" -> completed(body) && item.blocked() != null && item.blocked().equals(blocked);
                case "REJECTED" -> item.blocked() == null && body.path("blockedAt").isNull() && rejection(body.path("result"));
                default -> false;
            };
        }
        if (!number(body.path("status"), reply.status())) {
            return false;
        }
        return switch (reply.status()) {
            case 400 -> java.util.Set.of("SYS_INVALID_REQUEST", "SYS_VALIDATION_FAILED").contains(body.path("code").asString());
            case 404 -> CoordinationAbsence.valid(body, "BK_COORDINATION_OPERATION_NOT_FOUND",
                    "/internal/v1/coordination-operations/" + item.id());
            case 409 -> java.util.Set.of("BK_COORDINATION_CONTEXT_MISMATCH", "BK_STALE_FENCING_TOKEN",
                    "BK_COORDINATION_BLOCK_CONFLICT", "BK_COORDINATION_INVALID_STATE").contains(body.path("code").asString());
            case 415 -> "SYS_UNSUPPORTED_MEDIA_TYPE".equals(body.path("code").asString());
            default -> false;
        };
    }

    private void recordBlock(Pending item, LocalDateTime time, long deadline) {
        database.execute(deadline, () -> {
            if (item.equals(lock(item))) {
                jdbc.update("""
                        UPDATE coordination_operations SET operation_state='BLOCK_ESTABLISHED',booking_blocked_at=?,
                            updated_at=UTC_TIMESTAMP(6) WHERE id=?
                        """, time, item.id().toString());
            }
            return null;
        });
    }

    private void commit(Pending item, long deadline) {
        database.execute(deadline, () -> {
            if (item.blocked() != null && item.blocked().isBefore(item.start()) && !"CANCELLED".equals(item.status())
                    && item.equals(lock(item))) {
                var now = clock();
                jdbc.update("""
                        UPDATE showtimes SET status='CANCELLED',schedule_version=?,cancelled_at=?,updated_at=? WHERE id=?
                        """, Math.addExact(item.version(), 1), now, now, item.showtime());
                jdbc.update("""
                        UPDATE coordination_operations SET operation_state='LOCAL_COMMITTED',updated_at=? WHERE id=?
                        """, now, item.id().toString());
            }
            return null;
        });
    }

    private void finish(Pending item, String state, JsonNode result, long deadline) {
        database.execute(deadline, () -> {
            if (item.equals(lock(item))) {
                var now = clock();
                jdbc.update("""
                        UPDATE coordination_operations SET operation_state=?,terminal_result=?,completed_at=?,
                            updated_at=?,next_recovery_at=NULL WHERE id=?
                        """, state, result.toString(), now, now, item.id().toString());
                jdbc.update("UPDATE showtimes SET guard_state='IDLE',active_operation_id=NULL WHERE id=?", item.showtime());
            }
            return null;
        });
    }

    private Pending lock(Pending item) {
        jdbc.queryForObject("SELECT id FROM movies WHERE id=? FOR UPDATE", Long.class, item.movie());
        jdbc.queryForObject("SELECT id FROM screening_rooms WHERE id=? FOR UPDATE", Long.class, item.room());
        jdbc.queryForObject("SELECT id FROM showtimes WHERE id=? FOR UPDATE", Long.class, item.showtime());
        return current(item.id(), true);
    }

    private Pending current(UUID id, boolean lock) {
        return jdbc.query(FIELDS + MATCHED + " AND o.id=?" + (lock ? " FOR UPDATE" : ""), this::pending,
                id.toString()).stream().findFirst().orElse(null);
    }

    private Pending pending(java.sql.ResultSet row, int index) throws java.sql.SQLException {
        var start = row.getObject(11, LocalDateTime.class);
        var context = json.readTree(row.getString(6));
        if (!start.equals(timestamp(context.path("businessContext").path("startTime")))
                || !context.path("controlMetadata").path("abortIntent").isNull()) {
            throw new org.springframework.dao.DataIntegrityViolationException("Invalid cancellation context");
        }
        return new Pending(UUID.fromString(row.getString(1)), row.getLong(2), row.getLong(3), row.getLong(4),
                row.getString(5), start, row.getObject(7, LocalDateTime.class), row.getLong(8), row.getLong(9),
                row.getString(10));
    }

    private void defer(Pending item, long deadline) {
        database.execute(deadline, () -> jdbc.update("""
                UPDATE coordination_operations SET last_recovery_at=UTC_TIMESTAMP(6),
                    next_recovery_at=TIMESTAMPADD(SECOND,CASE recovery_count WHEN 0 THEN 5 WHEN 1 THEN 10
                        WHEN 2 THEN 20 ELSE 30 END,UTC_TIMESTAMP(6)),
                    recovery_count=LEAST(CAST(recovery_count AS SIGNED)+1,2147483647)
                WHERE id=? AND operation_state=?
                """, item.id().toString(), item.state()));
    }

    private LocalDateTime clock() {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private tools.jackson.databind.node.ObjectNode identity(Pending item) {
        return json.createObjectNode().put("operationId", item.id().toString())
                .put("scheduleVersion", item.version()).put("fencingToken", item.fence());
    }

    private JsonNode decode(BookingCoordinationTransport.Reply reply) {
        try {
            return reply.failure() == null ? (reply.status() == 404 ? json.reader()
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                    .readTree(reply.body()) : json.readTree(reply.body())) : null;
        } catch (JacksonException malformed) {
            return null;
        }
    }

    private static boolean matches(Pending item, JsonNode body) {
        return body != null && item.id().toString().equals(body.path("operationId").asString())
                && TYPE.equals(body.path("operationType").asString())
                && number(body.path("showtimeId"), item.showtime())
                && number(body.path("scheduleVersion"), item.version()) && number(body.path("fencingToken"), item.fence());
    }

    private static boolean number(JsonNode value, long expected) {
        return value.isIntegralNumber() && value.canConvertToLong() && value.asLong() == expected;
    }

    private static boolean rejection(JsonNode result) {
        return result.isObject() && result.size() == 2 && "REJECTED".equals(result.path("resultType").asString())
                && "BK_CANCELLATION_DEADLINE_EXCEEDED".equals(result.path("errorCode").asString());
    }

    private static boolean completed(JsonNode body) {
        var result = body.path("result");
        return "COMPLETED".equals(body.path("operationState").asString()) && result.isObject()
                && result.size() == 1 && "SHOWTIME_CANCELLED".equals(result.path("resultType").asString());
    }

    private static LocalDateTime timestamp(JsonNode value) {
        try {
            String raw = value.asString();
            if (!raw.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](\\.[0-9]{1,6})?Z")) {
                return null;
            }
            return LocalDateTime.ofInstant(Instant.parse(raw), ZoneOffset.UTC);
        } catch (java.time.DateTimeException invalid) {
            return null;
        }
    }

    private record Pending(UUID id, long showtime, long version, long fence, String state, LocalDateTime start,
                           LocalDateTime blocked, long movie, long room, String status) {}
}
