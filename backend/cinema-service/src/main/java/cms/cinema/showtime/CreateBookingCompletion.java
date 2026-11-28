package cms.cinema.showtime;

import java.time.LocalDateTime;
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
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row,index) -> row.getObject(1, LocalDateTime.class));
        jdbc.update("""
                UPDATE coordination_operations SET operation_state=?,terminal_result=?,completed_at=?,updated_at=?,
                    next_recovery_at=NULL WHERE id=?
                """, state, json.writeValueAsString(result), now, now, operation.toString());
        jdbc.update("UPDATE showtimes SET guard_state='IDLE',active_operation_id=NULL WHERE id=?", showtime);
        return true;
    }

    private static boolean validResult(String state, JsonNode result) {
        if (result == null || !result.isObject() || result.size() != 2) {
            return false;
        }
        if ("COMPLETED".equals(state)) {
            var order = result.path("orderId");
            return "BOOKING_CREATED".equals(result.path("resultType").asString())
                    && order.isIntegralNumber() && order.canConvertToLong() && order.asLong() > 0;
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
