package cms.booking.inventory;

import cms.booking.payment.PaymentTransport;
import cms.booking.security.BookingHttpProblems;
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
    private final BookingHttpProblems problems;
    private final JsonMapper json;
    private final URI cinema;

    BookingCreateIngress(PaymentTransport transport, BookingInventoryController inventory, CreateOrderProjection orders,
            BookingHttpProblems problems, JsonMapper json, @Value("${CMS_BOOKING_CINEMA_URL}") URI cinema) {
        this.transport = transport;
        this.inventory = inventory;
        this.orders = orders;
        this.problems = problems;
        this.json = json;
        this.cinema = cinema;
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
        var status = transport.cinemaCreateStatus(cinema, operation, trace, deadline);
        var observed = decode(status);
        long version;
        long observedFence = 0;
        if (status.status() == 200 && operation.toString().equals(observed.path("operationId").asString())
                && "CREATE_BOOKING".equals(observed.path("operationType").asString())
                && positive(observed.path("showtimeId")) > 0 && positive(observed.path("fencingToken")) > 0
                && positive(observed.path("scheduleVersion")) > 0 && observed.has("result")) {
            version = positive(observed.path("scheduleVersion"));
            observedFence = positive(observed.path("fencingToken"));
        } else if (status.status() == 404 && matchesProblem(observed, 404, "CS_COORDINATION_OPERATION_NOT_FOUND")) {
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
        var submitted = transport.cinemaCreateSubmit(cinema, showtime, payload.toString(), trace, deadline);
        var content = decode(submitted);
        if (submitted.status() != 200) {
            String code = content.path("code").asString();
            var mapped = matchesProblem(content, submitted.status(), code)
                    ? CreateResponseMapping.beforeAdmission(code)
                    : CreateResponseMapping.beforeAdmission(null);
            return problem(request, response, mapped.status(), mapped.code());
        }
        String disposition = content.path("admissionDisposition").asString();
        long fence = positive(content.path("fencingToken"));
        if (!operation.toString().equals(content.path("operationId").asString())
                || positive(content.path("showtimeId")) != showtime || positive(content.path("scheduleVersion")) != version
                || fence < 1 || !"CREATE_BOOKING".equals(content.path("operationType").asString())
                || !content.has("result")
                || (observedFence > 0 && (fence != observedFence || !"REPLAY".equals(disposition)))
                || !("NEW".equals(disposition) || "REPLAY".equals(disposition))) {
            return problem(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        }
        var mapping = CreateResponseMapping.durable(operation, owner, owner, true, disposition, false,
                content.path("operationState").asString(), content.path("result"));
        if (mapping.code() != null) {
            return problem(request, response, mapping.status(), mapping.code());
        }
        if (mapping.status() == 202) {
            return ResponseEntity.status(202).header("X-Correlation-ID", correlation)
                    .body(new Accepted(operation, "PROCESSING"));
        }
        var projection = orders.current(owner, mapping.orderId(), operation);
        if (projection.isEmpty()) {
            return problem(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        }
        return ResponseEntity.status(mapping.status()).header("X-Correlation-ID", correlation)
                .body(projection.get());
    }

    private JsonNode decode(PaymentTransport.Reply reply) {
        try {
            var value = reply.failure() == null ? json.readTree(reply.body()) : null;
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

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupported(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    record Accepted(UUID operationId, String operationStatus) {}
}
