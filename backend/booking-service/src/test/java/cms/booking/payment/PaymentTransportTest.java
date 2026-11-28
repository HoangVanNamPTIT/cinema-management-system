package cms.booking.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cms.booking.security.DirectionalServiceCredentials;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class PaymentTransportTest {
    @Test
    void usesDirectionalAuthenticationAndRejectsExpiredBudgetBeforeSending() throws Exception {
        var calls = new AtomicInteger();
        var headers = new AtomicReference<com.sun.net.httpserver.Headers>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/v1/payment-transactions", request -> {
            try (request) {
                calls.incrementAndGet();
                headers.set(request.getRequestHeaders());
                request.sendResponseHeaders(404, -1);
            }
        });
        server.start();
        try (var client = HttpClients.custom().disableAutomaticRetries().disableRedirectHandling().build()) {
            var sender = new PaymentTransport(client, credentials());
            try {
                var correlation = UUID.randomUUID();
                assertEquals(PaymentTransport.Failure.BUDGET_EXHAUSTED,
                        sender.query(origin(server), UUID.randomUUID(), correlation, System.nanoTime()).failure());
                assertEquals(0, calls.get());
                var reply = sender.query(origin(server), UUID.randomUUID(), correlation, PaymentTransport.workflowDeadline());
                assertEquals(404, reply.status());
                assertEquals(1, calls.get());
                assertEquals("payment-fixture", headers.get().getFirst("X-Service-Token"));
                assertNull(headers.get().getFirst("Authorization"));
                assertEquals(correlation.toString(), headers.get().getFirst("X-Correlation-ID"));
                int budget = Integer.parseInt(headers.get().getFirst("X-Workflow-Budget-Ms"));
                assertTrue(budget >= 1 && budget <= 1000);
            } finally {
                sender.stop();
            }
        } finally {
            server.stop(0);
        }
    }

    @Test
    void timesOutAnInFlightRequestWithoutRetry() throws Exception {
        var calls = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/v1/payment-transactions", request -> {
            try (request) {
                calls.incrementAndGet();
                java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(2));
                request.sendResponseHeaders(200, -1);
            }
        });
        server.start();
        try (var client = HttpClients.custom().disableAutomaticRetries().disableRedirectHandling().build()) {
            var sender = new PaymentTransport(client, credentials());
            try {
                assertEquals(PaymentTransport.Failure.TIMEOUT,
                        sender.query(origin(server), UUID.randomUUID(), UUID.randomUUID(), PaymentTransport.workflowDeadline()).failure());
                assertEquals(1, calls.get());
            } finally {
                sender.stop();
            }
        } finally {
            server.stop(0);
        }
    }

    private static DirectionalServiceCredentials credentials() {
        return new DirectionalServiceCredentials(new MockEnvironment()
                .withProperty("CMS_SVC_BOOKING_TO_CINEMA_TOKEN", "booking-fixture")
                .withProperty("CMS_SVC_CINEMA_TO_BOOKING_TOKEN", "cinema-fixture")
                .withProperty("CMS_SVC_BOOKING_TO_PAYMENT_TOKEN", "payment-fixture"));
    }

    private static URI origin(HttpServer server) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }
}
