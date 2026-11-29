package cms.booking.inventory;

import org.springframework.transaction.TransactionException;
import cms.booking.security.BookingHttpProblems;
import cms.booking.security.BookingInternalSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.regex.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
class BookingCoordinationStatus {
    private static final Pattern UUID = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    private final JdbcTemplate jdbc;
    private final CreateDatabaseDeadline database;
    private final BookingHttpProblems problems;
    private final JsonMapper json;

    BookingCoordinationStatus(JdbcTemplate jdbc, CreateDatabaseDeadline database, BookingHttpProblems problems, JsonMapper json) {
        this.jdbc = jdbc;
        this.database = database;
        this.problems = problems;
        this.json = json;
    }

    @GetMapping("/internal/v1/coordination-operations/{operationId}")
    ResponseEntity<Status> status(@PathVariable("operationId") String id, HttpServletRequest request) {
        if (!UUID.matcher(id).matches()) {
            throw new Problem(400, "SYS_VALIDATION_FAILED");
        }
        if (!(request.getAttribute(BookingInternalSecurity.DEADLINE) instanceof Long deadline)
                || deadline - System.nanoTime() <= 0) {
            throw new Problem(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
        var rows = database.execute(deadline, () -> jdbc.query("""
                SELECT showtime_id,schedule_version,fencing_token,operation_type,operation_state,blocked_at,terminal_result
                FROM booking_coordination_operations WHERE operation_id=?
                """, (row, index) -> {
                    var blocked = row.getObject("blocked_at", LocalDateTime.class);
                    String result = row.getString("terminal_result");
                    return new Status(id, row.getLong("schedule_version"), row.getLong("fencing_token"),
                            row.getLong("showtime_id"), row.getString("operation_type"), row.getString("operation_state"),
                            blocked == null ? null : blocked.toInstant(ZoneOffset.UTC),
                            result == null ? null : json.readTree(result));
                }, id));
        if (rows.isEmpty()) {
            throw new Problem(404, "BK_COORDINATION_OPERATION_NOT_FOUND");
        }
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(rows.getFirst());
    }

    @ExceptionHandler(Problem.class)
    void rejected(Problem failure, HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, failure.status, failure.getMessage());
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    void unavailable(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_DEPENDENCY_UNAVAILABLE");
    }

    record Status(String operationId, long scheduleVersion, long fencingToken, long showtimeId,
                  String operationType, String operationState, Instant blockedAt, JsonNode result) {}

    private static final class Problem extends RuntimeException {
        private final int status;

        Problem(int status, String code) {
            super(code);
            this.status = status;
        }
    }
}
