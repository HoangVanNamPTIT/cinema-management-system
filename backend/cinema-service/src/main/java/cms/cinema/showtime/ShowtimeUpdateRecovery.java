package cms.cinema.showtime;

import cms.cinema.web.CinemaRequestException;
import java.net.URI;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.function.Supplier;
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
class ShowtimeUpdateRecovery {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final CreateDatabaseDeadline database;
    private final ShowtimeUpdateTransaction updates;
    private final BookingCoordinationTransport transport;
    private final BookingCreateRemote breaker;
    private final String origin;

    ShowtimeUpdateRecovery(JdbcTemplate jdbc, JsonMapper json, CreateDatabaseDeadline database,
            ShowtimeUpdateTransaction updates, BookingCoordinationTransport transport, BookingCreateRemote breaker,
            @Value("${CMS_CINEMA_BOOKING_URL:}") String origin) {
        this.jdbc = jdbc;
        this.json = json;
        this.database = database;
        this.updates = updates;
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
        var ids = database.execute(deadline, () -> jdbc.queryForList("""
                SELECT id FROM coordination_operations
                WHERE operation_type='UPDATE_SHOWTIME' AND owner_service='CINEMA'
                    AND operation_state IN ('IN_PROGRESS','BLOCK_ESTABLISHED','LOCAL_COMMITTED')
                    AND next_recovery_at<=UTC_TIMESTAMP(6) ORDER BY next_recovery_at,id LIMIT 10
                """, String.class));
        for (String raw : ids) {
            if (deadline - System.nanoTime() <= 100_000_000) {
                return;
            }
            var id = UUID.fromString(raw);
            var work = updates.current(id, deadline);
            try {
                if (work != null) {
                    advance(work, deadline);
                }
            } catch (DataAccessException | TransactionException | CinemaRequestException guarded) {
                // Revalidation and transaction failures retain the operation and guard.
            }
            if (deadline - System.nanoTime() > 100_000_000) {
                database.execute(deadline, () -> jdbc.update("""
                        UPDATE coordination_operations SET last_recovery_at=UTC_TIMESTAMP(6),
                            next_recovery_at=TIMESTAMPADD(SECOND,CASE recovery_count WHEN 0 THEN 5 WHEN 1 THEN 10
                                WHEN 2 THEN 20 ELSE 30 END,UTC_TIMESTAMP(6)),
                            recovery_count=LEAST(CAST(recovery_count AS SIGNED)+1,2147483647)
                        WHERE id=? AND operation_state IN ('IN_PROGRESS','BLOCK_ESTABLISHED','LOCAL_COMMITTED')
                        """, raw));
            }
        }
    }

    private void advance(ShowtimeUpdateTransaction.Work work, long deadline) {
        var id = work.admission();
        if ("BLOCK_ESTABLISHED".equals(work.state())) {
            updates.commit(id, deadline);
            return;
        }
        boolean actual = id.target() != id.base();
        boolean committed = "LOCAL_COMMITTED".equals(work.state());
        if (committed && (actual ? !validPayload(work) : !work.synchronization().isMissingNode())) {
            return;
        }
        URI target = URI.create(origin);
        var observed = call(id, () -> transport.query(target, id.id(), UUID.randomUUID(), deadline), false);
        var body = decode(observed);
        var command = json.createObjectNode().put("operationId", id.id().toString())
                .put("scheduleVersion", id.base()).put("fencingToken", id.fence()).put("targetScheduleVersion", id.target());
        if (!committed) {
            if (observed.status() == 404) {
                if (!work.equals(updates.current(id.id(), deadline))) {
                    return;
                }
                observed = call(id, () -> transport.mutation(target, id.showtime(), "mutation-blocks",
                        command.toString(), deadline), false);
                body = decode(observed);
            }
            if (observed.status() == 200) {
                if ("BLOCK_ESTABLISHED".equals(body.path("operationState").asString())) {
                    updates.recordBookingBlock(id, deadline);
                } else if ("REJECTED".equals(body.path("operationState").asString())) {
                    updates.finish(id, true, body.path("result"), deadline);
                }
            }
            return;
        }
        if (observed.status() != 200) {
            return;
        }
        if (completed(id, body)) {
            updates.finish(id, false, body.path("result"), deadline);
            return;
        }
        if (!"BLOCK_ESTABLISHED".equals(body.path("operationState").asString())) {
            return;
        }
        if (actual) {
            var sync = command.deepCopy();
            sync.set("scheduleSnapshot", work.synchronization().path("scheduleSnapshot"));
            sync.set("roomLayout", work.synchronization().path("roomLayout"));
            var sent = call(id, () -> transport.mutation(target, id.showtime(), "schedule-sync", sync.toString(), deadline), true);
            if (sent.status() != 200) {
                return;
            }
        }
        var completion = call(id, () -> transport.mutation(target, id.showtime(), "mutation-completion",
                command.toString(), deadline), false);
        var result = decode(completion);
        if (completion.status() == 200 && completed(id, result)) {
            updates.finish(id, false, result.path("result"), deadline);
        }
    }

    private static boolean validPayload(ShowtimeUpdateTransaction.Work work) {
        var admission = work.admission();
        var target = admission.requested();
        var payload = work.synchronization();
        var schedule = payload.path("scheduleSnapshot");
        var layout = payload.path("roomLayout");
        return payload.isObject() && payload.size() == 2 && schedule.isObject() && schedule.size() == 7
                && number(schedule.path("movieId"), target.movie()) && number(schedule.path("roomId"), target.room())
                && number(schedule.path("ticketPrice"), target.price())
                && target.start().toInstant(ZoneOffset.UTC).toString().equals(schedule.path("startTime").asString())
                && admission.end().toInstant(ZoneOffset.UTC).toString().equals(schedule.path("endTime").asString())
                && schedule.path("movieTitle").isString() && schedule.path("roomName").isString()
                && layout.isObject() && layout.path("physicalSeats").isArray();
    }

    private BookingCoordinationTransport.Reply call(ShowtimeUpdateTransaction.Admission id,
            Supplier<BookingCoordinationTransport.Reply> send, boolean sync) {
        return breaker.cancellationCall(send, reply -> {
            var body = decode(reply);
            if (body == null) {
                return false;
            }
            if (reply.status() == 200) {
                if (!id.id().toString().equals(body.path("operationId").asString())) {
                    return false;
                }
                if (sync) {
                    return number(body.path("scheduleVersion"), id.target())
                            && java.util.Set.of("BLOCK_ESTABLISHED", "COMPLETED").contains(body.path("operationState").asString())
                            && body.path("inventoryInitialized").isBoolean()
                            && body.path("synchronized").isBoolean() && body.path("synchronized").asBoolean();
                }
                if (!"UPDATE_SHOWTIME".equals(body.path("operationType").asString())
                        || !number(body.path("showtimeId"), id.showtime()) || !number(body.path("scheduleVersion"), id.base())
                        || !number(body.path("fencingToken"), id.fence()) || !body.path("blockedAt").isNull()) {
                    return false;
                }
                return switch (body.path("operationState").asString()) {
                    case "BLOCK_ESTABLISHED" -> body.path("result").isNull();
                    case "COMPLETED" -> completed(id, body);
                    case "REJECTED" -> body.path("result").isObject() && body.path("result").size() == 2
                            && "REJECTED".equals(body.path("result").path("resultType").asString())
                            && "BK_SHOWTIME_HAS_BOOKING_HISTORY".equals(body.path("result").path("errorCode").asString());
                    default -> false;
                };
            }
            if (!number(body.path("status"), reply.status())) {
                return false;
            }
            return switch (reply.status()) {
                case 404 -> "BK_COORDINATION_OPERATION_NOT_FOUND".equals(body.path("code").asString());
                case 409 -> java.util.Set.of("BK_COORDINATION_CONTEXT_MISMATCH", "BK_STALE_FENCING_TOKEN",
                        "BK_COORDINATION_BLOCK_CONFLICT", "BK_COORDINATION_INVALID_STATE").contains(body.path("code").asString());
                default -> false;
            };
        });
    }

    private JsonNode decode(BookingCoordinationTransport.Reply reply) {
        try {
            return reply.failure() == null ? json.readTree(reply.body()) : null;
        } catch (JacksonException malformed) {
            return null;
        }
    }

    private static boolean completed(ShowtimeUpdateTransaction.Admission id, JsonNode body) {
        return body != null && "COMPLETED".equals(body.path("operationState").asString())
                && body.path("result").isObject() && body.path("result").size() == 2
                && "SHOWTIME_UPDATED".equals(body.path("result").path("resultType").asString())
                && number(body.path("result").path("targetScheduleVersion"), id.target());
    }

    private static boolean number(JsonNode value, long expected) {
        return value.isIntegralNumber() && value.canConvertToLong() && value.asLong() == expected;
    }
}
