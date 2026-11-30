package cms.cinema.showtime;

import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.transaction.TransactionException;
import org.springframework.dao.DataAccessException;
import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.security.CinemaInternalSecurity;
import cms.cinema.web.CinemaRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
class CreateBookingStatus {
    private static final Pattern UUID = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    private final JdbcTemplate jdbc;
    private final CreateDatabaseDeadline database;
    private final JsonMapper json;
    private final CinemaHttpProblems problems;

    CreateBookingStatus(JdbcTemplate jdbc, CreateDatabaseDeadline database, JsonMapper json, CinemaHttpProblems problems) {
        this.jdbc = jdbc;
        this.database = database;
        this.json = json;
        this.problems = problems;
    }

    @GetMapping("/internal/v1/coordination-operations/{operationId}")
    ResponseEntity<Status> status(@PathVariable("operationId") String id, HttpServletRequest request) {
        if (!UUID.matcher(id).matches()) {
            throw new CinemaRequestException(400, "SYS_VALIDATION_FAILED");
        }
        if (!(request.getAttribute(CinemaInternalSecurity.DEADLINE) instanceof Long deadline)
                || deadline - System.nanoTime() <= 0) {
            throw new CinemaRequestException(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
        var rows = database.execute(deadline, () -> jdbc.query("""
                SELECT showtime_id, operation_type, operation_state, schedule_version, fencing_token, terminal_result
                FROM coordination_operations
                WHERE id=? AND owner_service='BOOKING' AND operation_type='CREATE_BOOKING'
                """, (row, index) -> {
                    String stored = row.getString("terminal_result");
                    return new Status(id, row.getLong("showtime_id"), row.getString("operation_type"),
                            row.getString("operation_state"), row.getLong("schedule_version"),
                            row.getLong("fencing_token"), stored == null ? null : json.readTree(stored));
                }, id));
        if (rows.isEmpty()) {
            throw new CinemaRequestException(404, "CS_COORDINATION_OPERATION_NOT_FOUND");
        }
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(rows.getFirst());
    }

    @ExceptionHandler({DataAccessException.class,
            TransactionException.class})
    void unavailable(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, 503, "SYS_DEPENDENCY_UNAVAILABLE");
    }

    record Status(String operationId, long showtimeId, String operationType, String operationState,
                  long scheduleVersion, long fencingToken, JsonNode result) {}
}
