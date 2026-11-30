package cms.booking.payment;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PaymentRemoteTest {
    private final URI origin = URI.create("http://127.0.0.1");
    private final UUID correlation = UUID.randomUUID();
    private final PaymentRemote.Context context = new PaymentRemote.Context(
            UUID.randomUUID(), 1, 2, 100, "SUCCESS", Instant.parse("2026-11-28T00:00:00Z"));
    private final PaymentTransport transport = mock(PaymentTransport.class);
    private final CircuitBreakerRegistry registry = CircuitBreakerRegistry.ofDefaults();
    private final PaymentRemote remote = new PaymentRemote(transport, JsonMapper.builder().build(), registry);

    @Test
    void ignoresAuthThenOpensExecuteWithoutOpeningQuery() {
        when(transport.execute(any(), any(), any(), anyLong())).thenReturn(
                problem(403, "SYS_ACCESS_DENIED"));
        for (int i = 0; i < 6; i++) {
            assertEquals(PaymentRemote.Kind.AUTH_ERROR, execute());
        }
        when(transport.execute(any(), any(), any(), anyLong())).thenReturn(
                new PaymentTransport.Reply(200, "{}", null));
        for (int i = 0; i < 5; i++) {
            assertEquals(PaymentRemote.Kind.INVALID_RESPONSE, execute());
        }
        assertEquals(PaymentRemote.Kind.CIRCUIT_OPEN, execute());
        assertEquals(1, registry.find("CB03").orElseThrow().getMetrics().getNumberOfNotPermittedCalls());
        verify(transport, times(11)).execute(any(), any(), any(), anyLong());

        when(transport.query(any(), any(), any(), anyLong())).thenReturn(problem(404, "PS_TRANSACTION_NOT_FOUND"));
        assertEquals(PaymentRemote.Kind.NOT_FOUND, query(null));
        assertEquals(PaymentRemote.Kind.CONTEXT_MISMATCH, query(UUID.randomUUID()));
        assertEquals(2, registry.find("CB04").orElseThrow().getMetrics().getNumberOfSuccessfulCalls());
    }

    @Test
    void distinguishesDurableOutcomeFromTransportAmbiguityAndContextMismatch() {
        String body = """
                {"transactionId":"aaaaaaaa-0000-0000-0000-000000000001",
                 "paymentAttemptId":"%s","orderId":1,"userId":2,"amount":100,
                 "simulationOutcome":"SUCCESS","bookingAcceptedAt":"2026-11-28T00:00:00Z",
                 "status":"SUCCESS","acceptedAt":"2026-11-28T00:00:01Z","completedAt":"2026-11-28T00:00:02Z"}
                """.formatted(context.paymentAttemptId());
        when(transport.execute(any(), any(), any(), anyLong())).thenReturn(
                PaymentTransport.Reply.failed(PaymentTransport.Failure.TIMEOUT),
                new PaymentTransport.Reply(200, body, null),
                new PaymentTransport.Reply(200, body.replace("\"userId\":2", "\"userId\":3"), null),
                problem(409, "PS_ORDER_PAYMENT_RESERVED"));
        assertEquals(PaymentRemote.Kind.TIMEOUT, execute());
        assertEquals(PaymentRemote.Kind.SUCCESS, execute());
        assertEquals(PaymentRemote.Kind.CONTEXT_MISMATCH, execute());
        assertEquals(PaymentRemote.Kind.RESERVED_CONFLICT, execute());
    }

    @Test
    void threeSuccessfulHalfOpenProbesCloseOnlyTheQueryBreaker() throws InterruptedException {
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(new PaymentTransport.Reply(503, "", null));
        for (int i = 0; i < 5; i++) {
            assertEquals(PaymentRemote.Kind.REMOTE_ERROR, query(null));
        }
        assertEquals(PaymentRemote.Kind.CIRCUIT_OPEN, query(null));
        when(transport.execute(any(), any(), any(), anyLong())).thenReturn(problem(409, "PS_ORDER_PAYMENT_RESERVED"));
        assertEquals(PaymentRemote.Kind.RESERVED_CONFLICT, execute());

        Thread.sleep(10_100);
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(problem(404, "PS_TRANSACTION_NOT_FOUND"));
        for (int i = 0; i < 3; i++) {
            assertEquals(PaymentRemote.Kind.NOT_FOUND, query(null));
        }
        when(transport.query(any(), any(), any(), anyLong())).thenReturn(new PaymentTransport.Reply(503, "", null));
        assertEquals(PaymentRemote.Kind.REMOTE_ERROR, query(null));
        assertEquals(PaymentRemote.Kind.REMOTE_ERROR, query(null));
        verify(transport, times(10)).query(any(), any(), any(), anyLong());
    }

    private PaymentRemote.Kind execute() {
        return remote.execute(origin, context, correlation, PaymentTransport.workflowDeadline()).kind();
    }

    private PaymentRemote.Kind query(UUID known) {
        return remote.query(origin, context, known, correlation, PaymentTransport.workflowDeadline()).kind();
    }

    private static PaymentTransport.Reply problem(int status, String code) {
        return new PaymentTransport.Reply(status, "{\"status\":%d,\"code\":\"%s\"}".formatted(status, code), null);
    }
}
