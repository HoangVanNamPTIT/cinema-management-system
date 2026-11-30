package cms.booking.payment;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class PaymentRemote {
    private final PaymentTransport transport;
    private final JsonMapper json;
    private final CircuitBreaker execute;
    private final CircuitBreaker query;

    PaymentRemote(PaymentTransport transport, JsonMapper json, CircuitBreakerRegistry registry) {
        this.transport = transport;
        this.json = json;
        execute = breaker(registry, "CB03", 1500);
        query = breaker(registry, "CB04", 800);
    }

    Observation execute(URI origin, Context context, UUID correlation, long deadline) {
        String body = json.writeValueAsString(context);
        return call(execute, () -> transport.execute(origin, body, correlation, deadline), context, true);
    }

    Observation query(URI origin, Context context, UUID knownTransaction, UUID correlation, long deadline) {
        var observation = call(query, () -> transport.query(origin, context.paymentAttemptId(), correlation, deadline),
                context, false);
        if (knownTransaction != null && (observation.kind() == Kind.NOT_FOUND
                || (observation.transactionId() != null && !knownTransaction.equals(observation.transactionId())))) {
            return only(Kind.CONTEXT_MISMATCH);
        }
        return observation;
    }

    private Observation call(CircuitBreaker breaker, Supplier<PaymentTransport.Reply> send, Context context, boolean post) {
        try {
            return breaker.executeSupplier(() -> classify(send.get(), context, post));
        } catch (RemoteFailure failure) {
            return only(failure.kind);
        } catch (CallNotPermittedException open) {
            return only(Kind.CIRCUIT_OPEN);
        }
    }

    private Observation classify(PaymentTransport.Reply reply, Context context, boolean post) {
        if (reply.failure() != null) {
            throw new RemoteFailure(Kind.valueOf(reply.failure().name()));
        }
        int status = reply.status();
        if (status >= 500 && status <= 599) {
            throw new RemoteFailure(Kind.REMOTE_ERROR);
        }
        try {
            JsonNode document = json.readTree(reply.body());
            if (status == 200 || (status == 202 && post)) {
                return durable(document, context, post, status);
            }
            if (document.get("status") == null || !document.get("status").isIntegralNumber()
                    || document.get("status").asInt() != status) {
                throw new IllegalArgumentException();
            }
            String code = field(document, "code");
            if ((status == 401 && code.equals("SYS_AUTHENTICATION_REQUIRED"))
                    || (status == 403 && code.equals("SYS_ACCESS_DENIED"))) {
                throw new RemoteFailure(Kind.AUTH_ERROR);
            }
            if (!post && status == 404 && code.equals("PS_TRANSACTION_NOT_FOUND")) {
                return only(Kind.NOT_FOUND);
            }
            if (post && status == 409) {
                if (code.equals("PS_PAYMENT_CONTEXT_MISMATCH")) {
                    return only(Kind.CONTEXT_MISMATCH);
                }
                if (code.equals("PS_ORDER_PAYMENT_RESERVED")) {
                    return only(Kind.RESERVED_CONFLICT);
                }
            }
        } catch (RemoteFailure classified) {
            throw classified;
        } catch (RuntimeException malformed) {
            throw new RemoteFailure(Kind.INVALID_RESPONSE);
        }
        throw new RemoteFailure(Kind.INVALID_RESPONSE);
    }

    private static Observation durable(JsonNode document, Context context, boolean post, int status) {
        UUID transaction = uuid(document, "transactionId");
        UUID attempt = uuid(document, "paymentAttemptId");
        long order = id(document, "orderId");
        long owner = id(document, "userId");
        long amount = id(document, "amount");
        String outcome = field(document, "simulationOutcome");
        var booked = time(document, "bookingAcceptedAt");
        var accepted = time(document, "acceptedAt");
        String state = field(document, "status");
        boolean pending = state.equals("PENDING");
        var completed = document.get("completedAt");
        if (amount > 60_000_000 || !("SUCCESS".equals(outcome) || "FAILED".equals(outcome))
                || completed == null || (post && (status == 202) != pending)
                || (pending && !completed.isNull()) || (!pending && !state.equals(outcome))) {
            throw new IllegalArgumentException();
        }
        Instant finished = pending ? null : time(document, "completedAt");
        if (!attempt.equals(context.paymentAttemptId()) || order != context.orderId() || owner != context.userId()
                || amount != context.amount() || !outcome.equals(context.simulationOutcome())
                || !booked.equals(context.bookingAcceptedAt())) {
            return only(Kind.CONTEXT_MISMATCH);
        }
        return new Observation(Kind.valueOf(state), transaction, accepted, finished);
    }

    private static String field(JsonNode object, String name) {
        var value = object.get(name);
        if (value == null || !value.isString()) {
            throw new IllegalArgumentException();
        }
        return value.asString();
    }

    private static long id(JsonNode object, String name) {
        var value = object.get(name);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 1) {
            throw new IllegalArgumentException();
        }
        return value.asLong();
    }

    private static UUID uuid(JsonNode object, String name) {
        String text = field(object, name);
        UUID value = UUID.fromString(text);
        if (!value.toString().equals(text)) {
            throw new IllegalArgumentException();
        }
        return value;
    }

    private static Instant time(JsonNode object, String name) {
        String text = field(object, name);
        if (!text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](\\.[0-9]{1,6})?Z")) {
            throw new IllegalArgumentException();
        }
        return Instant.parse(text);
    }

    private static Observation only(Kind kind) {
        return new Observation(kind, null, null, null);
    }

    private static CircuitBreaker breaker(CircuitBreakerRegistry registry, String name, int slowMs) {
        return registry.circuitBreaker(name, CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10).minimumNumberOfCalls(5).failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10)).permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .slowCallRateThreshold(100).slowCallDurationThreshold(Duration.ofMillis(slowMs))
                .ignoreException(error -> error instanceof RemoteFailure failure
                        && (failure.kind == Kind.AUTH_ERROR || failure.kind == Kind.BUDGET_EXHAUSTED))
                .build());
    }

    enum Kind {
        PENDING, SUCCESS, FAILED, NOT_FOUND, TIMEOUT, CONNECTION_ERROR, CIRCUIT_OPEN, REMOTE_ERROR,
        AUTH_ERROR, CONTEXT_MISMATCH, RESERVED_CONFLICT, INVALID_RESPONSE, BUDGET_EXHAUSTED
    }

    record Context(UUID paymentAttemptId, long orderId, long userId, long amount,
                   String simulationOutcome, Instant bookingAcceptedAt) {}

    record Observation(Kind kind, UUID transactionId, Instant acceptedAt, Instant completedAt) {}

    private static final class RemoteFailure extends RuntimeException {
        private final Kind kind;

        RemoteFailure(Kind kind) {
            super(kind.name());
            this.kind = kind;
        }
    }
}
