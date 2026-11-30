package cms.cinema.showtime;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import cms.cinema.web.CinemaRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@ConditionalOnProperty(name = "cms.update.ingress.enabled", havingValue = "true")
class ShowtimeUpdateController {
    private final ShowtimeUpdateTransaction updates;
    private final ShowtimeUpdateRecovery recovery;
    private final CreateDatabaseDeadline database;
    private final JdbcTemplate jdbc;
    private final CinemaHttpProblems problems;

    ShowtimeUpdateController(ShowtimeUpdateTransaction updates, ShowtimeUpdateRecovery recovery,
            CreateDatabaseDeadline database, JdbcTemplate jdbc, CinemaHttpProblems problems) {
        this.updates = updates;
        this.recovery = recovery;
        this.database = database;
        this.jdbc = jdbc;
        this.problems = problems;
    }

    @PutMapping(path = "/api/v1/admin/showtimes/{showtimeId}", consumes = "application/json")
    ResponseEntity<?> update(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        long deadline = BookingCoordinationTransport.workflowDeadline();
        CinemaInput.requirePositiveId(showtime);
        var target = AdminShowtimeController.scheduleInput(body);
        if (target.start().getYear() < 1000) {
            throw new CinemaRequestException(422, "CS_SHOWTIME_START_TIME_INVALID");
        }
        if (!recovery.configured()) {
            throw new CinemaRequestException(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
        var candidate = UUID.randomUUID();
        String correlation = problems.correlationId(request);
        try {
            var operation = updates.admitPublic(candidate, showtime, new ShowtimeUpdateTransaction.Target(
                    target.movie(), target.room(), target.start(), target.price()), deadline);
            boolean first = candidate.equals(operation.id());
            boolean known = false;
            try {
                known = recovery.observePublic(operation.id(), first, deadline);
                if (known && (!first || operation.base() == operation.target())) {
                    for (int step = 0; step < 2 && updates.current(operation.id(), deadline) != null; step++) {
                        if (!recovery.observePublic(operation.id(), false, deadline)) {
                            known = false;
                            break;
                        }
                    }
                }
            } catch (CinemaRequestException changed) {
                // A concurrent worker may have completed, or commit revalidation may have failed.
                known = false;
            }
            return result(operation, known, correlation, deadline);
        } catch (DataAccessException | TransactionException uncertain) {
            throw unknown();
        }
    }

    private ResponseEntity<?> result(ShowtimeUpdateTransaction.Admission operation, boolean known,
            String correlation, long deadline) {
        var result = database.execute(deadline, () -> jdbc.query("""
                SELECT s.*,m.title,r.name AS room_name,NULL AS operation_type,o.operation_state,
                       JSON_UNQUOTE(JSON_EXTRACT(o.terminal_result,'$.errorCode')) AS rejection,
                       NULLIF(JSON_UNQUOTE(JSON_EXTRACT(o.operation_context,
                           '$.controlMetadata.abortIntent.causeErrorCode')),'null') AS abort_cause,
                       JSON_UNQUOTE(JSON_EXTRACT(o.terminal_result,'$.resultType')) AS result_type
                FROM coordination_operations o JOIN showtimes s ON s.id=o.showtime_id
                JOIN movies m ON m.id=s.movie_id JOIN screening_rooms r ON r.id=s.room_id
                WHERE o.id=? AND o.showtime_id=? AND o.operation_type='UPDATE_SHOWTIME'
                    AND o.owner_service='CINEMA' AND o.schedule_version=? AND o.fencing_token=?
                    AND (o.operation_state='REJECTED' OR (o.operation_state='ABORTED'
                         AND JSON_UNQUOTE(JSON_EXTRACT(o.terminal_result,'$.reasonCode'))='CO_SAFE_ABORTED')
                         OR (s.fencing_token=o.fencing_token AND
                        ((o.operation_state='COMPLETED' AND s.schedule_version=? AND s.guard_state='IDLE')
                         OR (o.operation_state IN ('BLOCK_ESTABLISHED','LOCAL_COMMITTED')
                             AND s.active_operation_id=o.id AND s.guard_state='MUTATION_IN_PROGRESS'
                             AND JSON_TYPE(JSON_EXTRACT(o.operation_context,'$.controlMetadata.abortIntent'))='NULL'
                             AND s.schedule_version=IF(o.operation_state='LOCAL_COMMITTED',?,?)))))
                """, (row, index) -> {
                    String state = row.getString("operation_state");
                    var item = "COMPLETED".equals(state) && "SHOWTIME_UPDATED".equals(row.getString("result_type"))
                            ? AdminShowtimeQuery.row(row, index) : null;
                    return new Snapshot(state, row.getString("rejection"), row.getString("abort_cause"), item);
                }, operation.id().toString(), operation.showtime(), operation.base(), operation.fence(),
                operation.target(), operation.target(), operation.base()).stream().findFirst().orElse(null));
        if (result != null) {
            if (result.item() != null) {
                return ResponseEntity.ok().header("X-Correlation-ID", correlation).body(result.item());
            }
            if ("REJECTED".equals(result.state()) && "BK_SHOWTIME_HAS_BOOKING_HISTORY".equals(result.rejection())) {
                throw new CinemaRequestException(409, "CS_SHOWTIME_HAS_BOOKING_HISTORY");
            }
            if ("ABORTED".equals(result.state())) {
                String cause = result.abortCause();
                if (cause == null) {
                    throw new CinemaRequestException(409, "SYS_OPERATION_ABORTED");
                }
                Integer status = ShowtimeUpdateTransaction.ABORT_CAUSES.get(cause);
                if (status != null) {
                    throw new CinemaRequestException(status, cause);
                }
                throw unknown();
            }
            if (known && ("BLOCK_ESTABLISHED".equals(result.state()) || "LOCAL_COMMITTED".equals(result.state()))) {
                return ResponseEntity.accepted().header("X-Correlation-ID", correlation)
                        .body(new Accepted(operation.id(), operation.showtime(), "PROCESSING"));
            }
        }
        throw unknown();
    }

    private static CinemaRequestException unknown() {
        return new CinemaRequestException(503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    private record Snapshot(String state, String rejection, String abortCause, AdminShowtimeQuery.Item item) {}
    private record Accepted(UUID operationId, long showtimeId, String operationStatus) {}
}
