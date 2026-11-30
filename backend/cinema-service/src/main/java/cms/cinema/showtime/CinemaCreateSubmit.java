package cms.cinema.showtime;

import org.springframework.transaction.TransactionException;
import org.springframework.dao.DataAccessException;
import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.security.CinemaInternalSecurity;
import cms.cinema.web.CinemaRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
@ConditionalOnProperty(name = "cms.create.ingress.enabled", havingValue = "true")
class CinemaCreateSubmit {
    private final CreateBookingDispatch dispatch;
    private final CinemaHttpProblems problems;
    private final JsonMapper json;
    private final URI origin;

    CinemaCreateSubmit(CreateBookingDispatch dispatch, CinemaHttpProblems problems, JsonMapper json,
            @Value("${CMS_CINEMA_BOOKING_URL}") URI origin) {
        this.dispatch = dispatch;
        this.problems = problems;
        this.json = json;
        this.origin = origin;
    }

    @PostMapping(path = "/internal/v1/showtimes/{showtimeId}/booking-operations", consumes = "application/json")
    ResponseEntity<Submit> submit(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        if (!body.isObject() || body.size() != 4 || !body.path("operationId").isString()
                || !body.path("showtimeSeatIds").isArray() || body.path("showtimeSeatIds").size() > 6) {
            throw invalid();
        }
        UUID operation;
        String id = body.path("operationId").asString();
        try {
            operation = UUID.fromString(id);
        } catch (IllegalArgumentException failure) {
            throw invalid();
        }
        if (!operation.toString().equals(id)) {
            throw invalid();
        }
        var seats = new ArrayList<Long>();
        body.path("showtimeSeatIds").forEach(seat -> seats.add(positive(seat)));
        long version = positive(body.path("expectedScheduleVersion"));
        long owner = positive(body.path("userId"));
        if (!(request.getAttribute(CinemaInternalSecurity.DEADLINE) instanceof Long deadline)
                || deadline - System.nanoTime() <= 0) {
            throw new CinemaRequestException(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
        String correlation = problems.correlationId(request);
        CreateBookingDispatch.Submission submission;
        try {
            submission = dispatch.submit(origin, operation, showtime, version, owner, seats,
                    UUID.fromString(correlation), deadline);
        } catch (DataAccessException | TransactionException failure) {
            throw new CinemaRequestException(503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        }
        if (submission.uncertain()) {
            throw new CinemaRequestException(503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        }
        var admission = submission.admission();
        var terminal = submission.terminal();
        String state = terminal == null ? admission.state() : terminal.state();
        JsonNode result = terminal == null
                ? admission.terminalResult() == null ? null : json.readTree(admission.terminalResult())
                : terminal.result();
        return ResponseEntity.ok().header("X-Correlation-ID", correlation).body(
                new Submit(id, showtime, "CREATE_BOOKING", state, version, admission.fence(), result,
                        submission.admissionDisposition()));
    }

    private static long positive(JsonNode node) {
        if (!node.isIntegralNumber() || !node.canConvertToLong() || node.asLong() < 1) {
            throw invalid();
        }
        return node.asLong();
    }

    private static CinemaRequestException invalid() {
        return new CinemaRequestException(400, "SYS_VALIDATION_FAILED");
    }

    record Submit(String operationId, long showtimeId, String operationType, String operationState,
                  long scheduleVersion, long fencingToken, JsonNode result,
                  CreateBookingDispatch.Disposition admissionDisposition) {}
}
