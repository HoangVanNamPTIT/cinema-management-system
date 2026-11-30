package cms.cinema.showtime;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.URI;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class BookingCreateRemote {
    private final BookingCoordinationTransport transport;
    private final JsonMapper json;
    private final CircuitBreaker circuit;

    BookingCreateRemote(BookingCoordinationTransport transport, JsonMapper json, CircuitBreakerRegistry registry) {
        this.transport = transport;
        this.json = json;
        circuit = registry.circuitBreaker("CB02", CircuitBreakerConfig.custom()
                .slidingWindowSize(10).minimumNumberOfCalls(5).failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10)).permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .slowCallRateThreshold(100).slowCallDurationThreshold(Duration.ofMillis(800))
                .ignoreExceptions(Ignored.class).build());
    }

    Outcome dispatch(URI origin, CreateBookingAdmission.Admission admission, UUID correlation, long deadline) {
        var identity = new Identity(admission.id(), admission.showtime(), admission.version(), admission.fence());
        var context = json.readTree(admission.context()).path("businessContext");
        var body = json.createObjectNode().put("operationId", identity.id().toString())
                .put("scheduleVersion", identity.version()).put("fencingToken", identity.fence());
        for (String field : Set.of("userId", "showtimeSeatIds", "scheduleSnapshot")) {
            body.set(field, context.required(field));
        }
        return call(identity, true, () -> transport.execute(origin, identity.showtime(), body.toString(), correlation, deadline));
    }

    Outcome query(URI origin, Identity identity, long deadline) {
        return call(identity, false, () -> transport.query(origin, identity.id(), UUID.randomUUID(), deadline));
    }

    Outcome abort(URI origin, Identity identity, JsonNode context, long deadline) {
        var body = json.createObjectNode().put("showtimeId", identity.showtime()).put("operationType", "CREATE_BOOKING")
                .put("scheduleVersion", identity.version()).put("fencingToken", identity.fence());
        body.set("businessContext", context);
        return call(identity, true, () -> transport.abort(origin, identity.id(), body.toString(), deadline));
    }

    BookingCoordinationTransport.Reply cancellationCall(Supplier<BookingCoordinationTransport.Reply> send,
            Predicate<BookingCoordinationTransport.Reply> valid) {
        try {
            return circuit.executeSupplier(() -> {
                var reply = send.get();
                if (reply.failure() == BookingCoordinationTransport.Failure.BUDGET_EXHAUSTED) {
                    throw new Ignored();
                }
                if (reply.failure() != null || reply.status() >= 500) {
                    throw new InvalidRemote();
                }
                if (reply.status() == 401 || reply.status() == 403) {
                    var body = json.readTree(reply.body());
                    String code = reply.status() == 401 ? "SYS_AUTHENTICATION_REQUIRED" : "SYS_ACCESS_DENIED";
                    if (matches(body.path("status"), reply.status()) && code.equals(body.path("code").asString())) {
                        throw new Ignored();
                    }
                    throw new InvalidRemote();
                }
                if (!valid.test(reply)) {
                    throw new InvalidRemote();
                }
                return reply;
            });
        } catch (CallNotPermittedException | Ignored | InvalidRemote unavailable) {
            return new BookingCoordinationTransport.Reply(0, "", BookingCoordinationTransport.Failure.INVALID_RESPONSE);
        }
    }

    private Outcome call(Identity identity, boolean post, Supplier<BookingCoordinationTransport.Reply> send) {
        try {
            return circuit.executeSupplier(() -> classify(identity, post, send.get()));
        } catch (CallNotPermittedException | Ignored | InvalidRemote unavailable) {
            return new Outcome(null, null);
        }
    }

    private Outcome classify(Identity identity, boolean post, BookingCoordinationTransport.Reply reply) {
        if (reply.failure() == BookingCoordinationTransport.Failure.BUDGET_EXHAUSTED) {
            throw new Ignored();
        }
        if (reply.failure() != null || reply.status() >= 500) {
            throw new InvalidRemote();
        }
        try {
            var body = reply.status() == 404 ? json.reader()
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                    .readTree(reply.body()) : json.readTree(reply.body());
            if (reply.status() != 200) {
                return problem(identity.id(), post, reply.status(), body);
            }
            if (!identity.id().toString().equals(body.path("operationId").asString())
                    || !matches(body.path("showtimeId"), identity.showtime())
                    || !matches(body.path("scheduleVersion"), identity.version())
                    || !matches(body.path("fencingToken"), identity.fence())
                    || !"CREATE_BOOKING".equals(body.path("operationType").asString())
                    || !body.path("blockedAt").isNull()) {
                throw new InvalidRemote();
            }
            String state = body.path("operationState").asString();
            var result = body.path("result");
            if (("IN_PROGRESS".equals(state) && result.isNull()) || CreateBookingCompletion.validResult(state, result)) {
                return new Outcome(state, result);
            }
            throw new InvalidRemote();
        } catch (tools.jackson.core.JacksonException malformed) {
            throw new InvalidRemote();
        }
    }

    private static Outcome problem(UUID operation, boolean post, int status, JsonNode body) {
        if (body == null || !matches(body.path("status"), status) || !body.path("code").isString()) {
            throw new InvalidRemote();
        }
        String code = body.path("code").asString();
        if ((status == 401 && code.equals("SYS_AUTHENTICATION_REQUIRED"))
                || (status == 403 && code.equals("SYS_ACCESS_DENIED"))) {
            throw new Ignored();
        }
        if (!post && status == 404 && CoordinationAbsence.valid(body, "BK_COORDINATION_OPERATION_NOT_FOUND",
                "/internal/v1/coordination-operations/" + operation)) {
            return new Outcome(null, null, true);
        }
        if ((status == 400 && Set.of("SYS_INVALID_REQUEST", "SYS_VALIDATION_FAILED").contains(code))
                || (post && status == 409 && Set.of("BK_COORDINATION_CONTEXT_MISMATCH", "BK_STALE_FENCING_TOKEN",
                        "BK_COORDINATION_BLOCK_CONFLICT", "BK_COORDINATION_INVALID_STATE",
                        "BK_COORDINATION_ABORT_NOT_ALLOWED").contains(code))
                || (post && status == 415 && code.equals("SYS_UNSUPPORTED_MEDIA_TYPE"))) {
            return new Outcome(null, null);
        }
        throw new InvalidRemote();
    }

    private static boolean matches(JsonNode node, long expected) {
        return node.isIntegralNumber() && node.canConvertToLong() && node.asLong() == expected;
    }

    record Identity(UUID id, long showtime, long version, long fence) {}
    record Outcome(String state, JsonNode result, boolean absent) {
        Outcome(String state, JsonNode result) {
            this(state, result, false);
        }
    }
    private static final class Ignored extends RuntimeException {}
    private static final class InvalidRemote extends RuntimeException {}
}
