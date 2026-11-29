package cms.cinema.showtime;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class CreateBookingCompletion {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    CreateBookingCompletion(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    JsonNode requestAbort(BookingCreateRemote.Identity identity) {
        var guard = jdbc.queryForList("""
                SELECT id FROM showtimes WHERE id=? AND schedule_version=? AND fencing_token=?
                  AND guard_state='BOOKING_IN_PROGRESS' AND active_operation_id=? FOR UPDATE
                """, Long.class, identity.showtime(), identity.version(), identity.fence(), identity.id().toString());
        if (guard.isEmpty()) {
            return null;
        }
        var contexts = jdbc.queryForList("""
                SELECT operation_context FROM coordination_operations
                WHERE id=? AND showtime_id=? AND schedule_version=? AND fencing_token=?
                  AND operation_type='CREATE_BOOKING' AND owner_service='BOOKING'
                  AND operation_state='IN_PROGRESS' FOR UPDATE
                """, String.class, identity.id().toString(), identity.showtime(), identity.version(), identity.fence());
        if (contexts.isEmpty()) {
            return null;
        }
        var context = json.readTree(contexts.getFirst());
        var business = context.path("businessContext");
        var intent = context.path("controlMetadata").path("abortIntent");
        if (!business.isObject() || (!intent.isNull() && !intent.isObject())) {
            return null;
        }
        if (intent.isNull()) {
            var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)",
                    (row, index) -> row.getObject(1, LocalDateTime.class));
            var value = json.createObjectNode().put("requestedAt", now.toInstant(ZoneOffset.UTC).toString())
                    .putNull("causeErrorCode");
            jdbc.update("""
                    UPDATE coordination_operations
                    SET operation_context=JSON_SET(operation_context,'$.controlMetadata.abortIntent',CAST(? AS JSON)),
                        updated_at=? WHERE id=?
                    """, value.toString(), now, identity.id().toString());
        }
        return business;
    }

    // Only validated terminal evidence from the authenticated Booking response enters this transaction.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    boolean complete(UUID operation, long showtime, long version, long fence, String state, JsonNode result) {
        if (!validResult(state, result)) {
            return false;
        }
        var guard = jdbc.query("""
                SELECT schedule_version,fencing_token,guard_state,active_operation_id
                FROM showtimes WHERE id=? FOR UPDATE
                """, (row, index) -> row.getLong(1) == version && row.getLong(2) == fence
                && "BOOKING_IN_PROGRESS".equals(row.getString(3))
                && operation.toString().equals(row.getString(4)), showtime);
        var ledger = jdbc.query("""
                SELECT operation_state,terminal_result FROM coordination_operations
                WHERE id=? AND showtime_id=? AND schedule_version=? AND fencing_token=?
                  AND operation_type='CREATE_BOOKING' AND owner_service='BOOKING' FOR UPDATE
                """, (row, index) -> new Stored(row.getString(1), row.getString(2)),
                operation.toString(), showtime, version, fence);
        if (ledger.isEmpty()) {
            return false;
        }
        var stored = ledger.getFirst();
        if (stored.result() != null) {
            return state.equals(stored.state()) && json.readTree(stored.result()).equals(result);
        }
        if (!"IN_PROGRESS".equals(stored.state()) || guard.isEmpty() || !guard.getFirst()) {
            return false;
        }
        if ("ABORTED".equals(state) && !Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT JSON_TYPE(JSON_EXTRACT(operation_context, '$.controlMetadata.abortIntent'))='OBJECT'
                FROM coordination_operations WHERE id=?
                """, Boolean.class, operation.toString()))) {
            return false;
        }
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row,index) -> row.getObject(1, LocalDateTime.class));
        jdbc.update("""
                UPDATE coordination_operations SET operation_state=?,terminal_result=?,completed_at=?,updated_at=?,
                    next_recovery_at=NULL WHERE id=?
                """, state, json.writeValueAsString(result), now, now, operation.toString());
        jdbc.update("UPDATE showtimes SET guard_state='IDLE',active_operation_id=NULL WHERE id=?", showtime);
        return true;
    }

    static boolean validResult(String state, JsonNode result) {
        if (result == null || !result.isObject() || result.size() != 2) {
            return false;
        }
        if ("COMPLETED".equals(state)) {
            var order = result.path("orderId");
            return "BOOKING_CREATED".equals(result.path("resultType").asString())
                    && order.isIntegralNumber() && order.canConvertToLong() && order.asLong() > 0;
        }
        if ("ABORTED".equals(state)) {
            return "ABORTED".equals(result.path("resultType").asString())
                    && "CO_SAFE_ABORTED".equals(result.path("reasonCode").asString());
        }
        if ("REJECTED".equals(state) && "REJECTED".equals(result.path("resultType").asString())) {
            return switch (result.path("errorCode").asString()) {
                case "BK_SHOWTIME_NOT_ELIGIBLE", "BK_SEAT_UNAVAILABLE", "BK_SEAT_NOT_IN_SHOWTIME" -> true;
                default -> false;
            };
        }
        return false;
    }

    private record Stored(String state, String result) {}
}
