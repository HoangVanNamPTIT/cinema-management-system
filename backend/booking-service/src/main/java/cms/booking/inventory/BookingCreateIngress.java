package cms.booking.inventory;

import org.springframework.transaction.TransactionException;
import org.springframework.dao.DataAccessException;
import cms.booking.payment.PaymentTransport;
import cms.booking.security.BookingHttpProblems;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.util.Collections;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
@ConditionalOnProperty(name = "cms.create.ingress.enabled", havingValue = "true")
class BookingCreateIngress {
    private final PaymentTransport transport;
    private final BookingInventoryController inventory;
    private final CreateOrderProjection orders;
    private final CreateDatabaseDeadline database;
    private final BookingHttpProblems problems;
    private final JsonMapper json;
    private final URI cinema;
    private final CinemaCircuit breaker;

    BookingCreateIngress(PaymentTransport transport, BookingInventoryController inventory, CreateOrderProjection orders, CreateDatabaseDeadline database,
            BookingHttpProblems problems, JsonMapper json, CinemaCircuit breaker,
            @Value("${CMS_BOOKING_CINEMA_URL}") URI cinema) {
        this.transport = transport;
        this.inventory = inventory;
        this.orders = orders;
        this.database = database;
        this.problems = problems;
        this.json = json;
        this.cinema = cinema;
        this.breaker = breaker;
    }

    @PostMapping(path = "/api/v1/booking-orders", consumes = "application/json")
    ResponseEntity<?> submit(@AuthenticationPrincipal Jwt jwt, @RequestBody JsonNode body,
            HttpServletRequest request, HttpServletResponse response) throws IOException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        long owner = Long.parseLong(jwt.getSubject());
        String correlation = problems.correlationId(request);
        var headers = Collections.list(request.getHeaders("Idempotency-Key"));
        if (headers.size() != 1) {
            return problem(request, response, 400, "SYS_INVALID_REQUEST");
        }
        var operation = canonical(headers.getFirst());
        var requested = body.path("seatIds");
        long showtime = positive(body.path("showtimeId"));
        if (operation == null || !body.isObject() || body.size() != 2 || showtime < 1 || !requested.isArray()
                || requested.isEmpty() || requested.size() > 6) {
            return problem(request, response, 400, "SYS_VALIDATION_FAILED");
        }
        var seats = new TreeSet<Long>();
        for (var seat : requested) {
            long id = positive(seat);
            if (id < 1 || !seats.add(id)) {
                return problem(request, response, 400, "SYS_VALIDATION_FAILED");
            }
        }
        UUID trace = UUID.fromString(correlation);
        var observed = breaker.call(() -> validate(transport.cinemaCreateStatus(cinema, operation, trace, deadline),
                operation, 0, 0, 0, false));
        long version;
        long observedFence = 0;
        if (!observed.has("code")) {
            version = positive(observed.path("scheduleVersion"));
            observedFence = positive(observed.path("fencingToken"));
        } else if (matchesProblem(observed, 404, "CS_COORDINATION_OPERATION_NOT_FOUND")) {
            try {
                version = inventory.layout(showtime, correlation, deadline).getBody().scheduleVersion();
            } catch (BookingInventoryController.Problem failure) {
                var mapped = CreateResponseMapping.beforeAdmission(failure.getMessage());
                if ("BK_SHOWTIME_NOT_ELIGIBLE".equals(failure.getMessage())
                        || "BK_SHOWTIME_NOT_FOUND".equals(failure.getMessage())) {
                    return problem(request, response, "BK_SHOWTIME_NOT_FOUND".equals(failure.getMessage()) ? 404 : 409,
                            failure.getMessage());
                }
                return problem(request, response, mapped.status(), mapped.code());
            }
        } else {
            return problem(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        }
        var payload = json.createObjectNode().put("operationId", operation.toString())
                .put("userId", owner).put("expectedScheduleVersion", version);
        var array = payload.putArray("showtimeSeatIds");
        seats.forEach(array::add);
        long knownFence = observedFence;
        var content = breaker.call(() -> validate(transport.cinemaCreateSubmit(cinema, showtime, payload.toString(),
                trace, deadline), operation, showtime, version, knownFence, true));
        if (content.has("code")) {
            var mapped = CreateResponseMapping.beforeAdmission(content.path("code").asString());
            return problem(request, response, mapped.status(), mapped.code());
        }
        String disposition = content.path("admissionDisposition").asString();
        var mapping = CreateResponseMapping.durable(operation, owner, owner, true, disposition, false,
                content.path("operationState").asString(), content.path("result"));
        if (mapping.code() != null) {
            return problem(request, response, mapping.status(), mapping.code());
        }
        if (mapping.status() == 202) {
            return ResponseEntity.status(202).header("X-Correlation-ID", correlation)
                    .body(new Accepted(operation, "PROCESSING"));
        }
        var projection = database.execute(deadline, () -> orders.current(owner, mapping.orderId(), operation));
        if (projection.isEmpty()) {
            return problem(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        }
        return ResponseEntity.status(mapping.status()).header("X-Correlation-ID", correlation)
                .body(projection.get());
    }

    private JsonNode validate(PaymentTransport.Reply reply, UUID operation, long showtime, long version,
            long knownFence, boolean submit) {
        if (reply.failure() == PaymentTransport.Failure.BUDGET_EXHAUSTED) {
            throw new CinemaCircuit.Ignored();
        }
        if (reply.failure() != null) {
            throw new CinemaCircuit.Technical();
        }
        var body = decode(reply);
        if (reply.status() != 200) {
            String code = body.path("code").asString();
            int status = reply.status();
            if (status >= 500) {
                var mapped = CreateResponseMapping.beforeAdmission(code);
                if (submit && matchesProblem(body, status, code) && mapped.status() == status) {
                    throw new CinemaCircuit.Technical(mapped);
                }
                throw new CinemaCircuit.Technical();
            }
            if ((status == 401 && matchesProblem(body, status, "SYS_AUTHENTICATION_REQUIRED"))
                    || (status == 403 && matchesProblem(body, status, "SYS_ACCESS_DENIED"))) {
                throw new CinemaCircuit.Ignored();
            }
            if (matchesProblem(body, status, code)
                    && ((status == 400 && ("SYS_INVALID_REQUEST".equals(code) || "SYS_VALIDATION_FAILED".equals(code)))
                    || (!submit && status == 404 && CoordinationAbsence.valid(body, "CS_COORDINATION_OPERATION_NOT_FOUND",
                            "/internal/v1/coordination-operations/" + operation))
                    || (submit && (status == 404 || status == 409)
                    && CreateResponseMapping.beforeAdmission(code).status() == status)
                    || (submit && status == 415 && "SYS_UNSUPPORTED_MEDIA_TYPE".equals(code))
                    || (submit && status == 422 && "SYS_BUSINESS_RULE_VIOLATION".equals(code)))) {
                return body;
            }
            throw new CinemaCircuit.Technical();
        }
        String disposition = body.path("admissionDisposition").asString();
        long fence = positive(body.path("fencingToken"));
        if (body.has("code") || !operation.toString().equals(body.path("operationId").asString())
                || positive(body.path("showtimeId")) < 1 || positive(body.path("scheduleVersion")) < 1
                || fence < 1 || !"CREATE_BOOKING".equals(body.path("operationType").asString())
                || !body.has("result") || (!submit && body.has("admissionDisposition"))
                || (submit && (positive(body.path("showtimeId")) != showtime
                        || positive(body.path("scheduleVersion")) != version
                        || !("NEW".equals(disposition) || "REPLAY".equals(disposition))
                        || (knownFence > 0 && (fence != knownFence || !"REPLAY".equals(disposition)))))) {
            throw new CinemaCircuit.Technical();
        }
        var mapped = CreateResponseMapping.durable(operation, 1, 1, true, submit ? disposition : "REPLAY",
                false, body.path("operationState").asString(), body.path("result"));
        if (mapped.status() == 503) {
            throw new CinemaCircuit.Technical();
        }
        return body;
    }

    private JsonNode decode(PaymentTransport.Reply reply) {
        try {
            var value = reply.failure() == null ? (reply.status() == 404 ? json.reader()
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                    .readTree(reply.body()) : json.readTree(reply.body())) : null;
            return value != null && value.isObject() ? value : json.createObjectNode();
        } catch (tools.jackson.core.JacksonException malformed) {
            return json.createObjectNode();
        }
    }

    private static boolean matchesProblem(JsonNode node, int status, String code) {
        return positive(node.path("status")) == status && code.equals(node.path("code").asString());
    }

    private static long positive(JsonNode value) {
        return value.isIntegralNumber() && value.canConvertToLong() && value.asLong() > 0 ? value.asLong() : 0;
    }

    private static UUID canonical(String text) {
        try {
            var id = UUID.fromString(text);
            return id.toString().equals(text) ? id : null;
        } catch (IllegalArgumentException malformed) {
            return null;
        }
    }

    private ResponseEntity<?> problem(HttpServletRequest request, HttpServletResponse response, int status, String code)
            throws IOException {
        problems.write(request, response, status, code);
        return null;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    void malformed(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(CinemaCircuit.Technical.class)
    void technical(CinemaCircuit.Technical failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, failure.response().status(), failure.response().code());
    }

    @ExceptionHandler({CinemaCircuit.Ignored.class, CallNotPermittedException.class})
    void outcomeUnknown(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    @ExceptionHandler({DataAccessException.class,
            TransactionException.class})
    void databaseFailure(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupported(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    record Accepted(UUID operationId, String operationStatus) {}
}
