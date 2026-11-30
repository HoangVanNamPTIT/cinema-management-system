package cms.cinema.showtime;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import cms.cinema.web.CinemaRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "cms.cancel.ingress.enabled", havingValue = "true")
class ShowtimeCancellationController {
    private final ShowtimeCancellationAdmission admission;
    private final ShowtimeCancellationRecovery recovery;
    private final CreateDatabaseDeadline database;
    private final JdbcTemplate jdbc;
    private final CinemaHttpProblems problems;

    ShowtimeCancellationController(ShowtimeCancellationAdmission admission, ShowtimeCancellationRecovery recovery,
            CreateDatabaseDeadline database, JdbcTemplate jdbc, CinemaHttpProblems problems) {
        this.admission = admission;
        this.recovery = recovery;
        this.database = database;
        this.jdbc = jdbc;
        this.problems = problems;
    }

    @PostMapping("/api/v1/admin/showtimes/{showtimeId}/cancel")
    ResponseEntity<?> cancel(@PathVariable("showtimeId") long showtime, HttpServletRequest request) throws IOException {
        long deadline = BookingCoordinationTransport.workflowDeadline();
        CinemaInput.requirePositiveId(showtime);
        if (request.getInputStream().read() != -1) {
            throw new CinemaRequestException(400, "SYS_INVALID_REQUEST");
        }
        String correlation = problems.correlationId(request);
        try {
            return cancel(showtime, correlation, deadline);
        } catch (DataAccessException | TransactionException uncertain) {
            throw unknown();
        }
    }

    private ResponseEntity<?> cancel(long showtime, String correlation, long deadline) {
        var state = state(showtime, deadline);
        if (state.completed()) {
            return completed(showtime, correlation, deadline);
        }
        UUID operation = state.cancellation();
        boolean firstDispatch = false;
        if (operation == null) {
            if (!recovery.configured()) {
                throw new CinemaRequestException(503, "SYS_DEPENDENCY_UNAVAILABLE");
            }
            UUID candidate = UUID.randomUUID();
            try {
                admission.admit(candidate, showtime, deadline);
                operation = candidate;
                firstDispatch = true;
            } catch (CinemaRequestException failedAdmission) {
                if (!"CS_COORDINATION_GUARD_BUSY".equals(failedAdmission.getMessage())
                        && !"CS_SHOWTIME_INVALID_STATE".equals(failedAdmission.getMessage())) {
                    throw failedAdmission;
                }
                var current = state(showtime, deadline);
                if (current.completed()) {
                    return completed(showtime, correlation, deadline);
                }
                operation = current.cancellation();
                if (operation == null) {
                    throw failedAdmission;
                }
            }
        }
        boolean known = recovery.observePublic(operation, firstDispatch, deadline);
        var updated = state(showtime, deadline);
        if (updated.completed()) {
            return completed(showtime, correlation, deadline);
        }
        UUID admitted = operation;
        boolean rejected = database.execute(deadline, () -> Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM coordination_operations WHERE id=? AND showtime_id=?
                    AND operation_type='CANCEL_SHOWTIME' AND owner_service='CINEMA' AND operation_state='REJECTED'
                    AND JSON_UNQUOTE(JSON_EXTRACT(terminal_result,'$.errorCode'))='BK_CANCELLATION_DEADLINE_EXCEEDED')
                """, Boolean.class, admitted.toString(), showtime)));
        if (rejected) {
            throw new CinemaRequestException(409, "CS_SHOWTIME_ALREADY_STARTED");
        }
        if (known && admitted.equals(updated.cancellation()) && updated.blockKnown()) {
            return ResponseEntity.accepted().header("X-Correlation-ID", correlation)
                    .body(new Accepted(admitted, showtime, "PROCESSING"));
        }
        throw unknown();
    }

    private Snapshot state(long showtime, long deadline) {
        return database.execute(deadline, () -> jdbc.query("""
                SELECT o.id,o.operation_state,
                       (s.status='CANCELLED' AND s.guard_state='IDLE' AND EXISTS (
                           SELECT 1 FROM coordination_operations done WHERE done.showtime_id=s.id
                               AND done.operation_type='CANCEL_SHOWTIME' AND done.owner_service='CINEMA'
                               AND done.operation_state='COMPLETED' AND done.fencing_token=s.fencing_token
                               AND done.schedule_version=s.schedule_version-1
                               AND JSON_UNQUOTE(JSON_EXTRACT(done.terminal_result,'$.resultType'))='SHOWTIME_CANCELLED'
                       )) AS completed
                FROM showtimes s LEFT JOIN coordination_operations o ON o.id=s.active_operation_id
                    AND o.showtime_id=s.id AND o.fencing_token=s.fencing_token AND o.owner_service='CINEMA'
                    AND o.operation_type='CANCEL_SHOWTIME' AND s.guard_state='MUTATION_IN_PROGRESS'
                    AND o.operation_state IN ('IN_PROGRESS','BLOCK_ESTABLISHED','LOCAL_COMMITTED')
                    AND s.schedule_version=o.schedule_version+(o.operation_state='LOCAL_COMMITTED')
                WHERE s.id=?
                """, (row, index) -> {
                    String id = row.getString(1);
                    String opState = row.getString(2);
                    return new Snapshot(id == null ? null : UUID.fromString(id),
                            "BLOCK_ESTABLISHED".equals(opState) || "LOCAL_COMMITTED".equals(opState),
                            row.getBoolean("completed"));
                }, showtime).stream().findFirst()
                .orElseThrow(() -> new CinemaRequestException(404, "CS_SHOWTIME_NOT_FOUND")));
    }

    private ResponseEntity<?> completed(long showtime, String correlation, long deadline) {
        var value = database.execute(deadline, () -> jdbc.queryForObject("""
                SELECT s.*,m.title,r.name AS room_name,NULL AS operation_type
                FROM showtimes s JOIN movies m ON m.id=s.movie_id JOIN screening_rooms r ON r.id=s.room_id
                WHERE s.id=? AND s.status='CANCELLED' AND s.guard_state='IDLE'
                """, AdminShowtimeQuery::row, showtime));
        return ResponseEntity.ok().header("X-Correlation-ID", correlation).body(value);
    }

    private static CinemaRequestException unknown() {
        return new CinemaRequestException(503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    private record Snapshot(UUID cancellation, boolean blockKnown, boolean completed) {}
    private record Accepted(UUID operationId, long showtimeId, String operationStatus) {}
}
