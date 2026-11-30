package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cms.cinema.security.DirectionalServiceCredentials;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class BookingCoordinationTransportTest {
    @Test
    void dropsExpiredBudgetAndBoundsAuthenticatedSlowResponseWithoutRetry() throws Exception {
        var calls = new AtomicInteger();
        var budget = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/v1/coordination-operations/", request -> {
            try (request) {
                var headers = request.getRequestHeaders();
                if ("cinema-fixture".equals(headers.getFirst("X-Service-Token"))
                        && headers.getFirst("Authorization") == null) {
                    budget.set(Integer.parseInt(headers.getFirst("X-Workflow-Budget-Ms")));
                }
                calls.incrementAndGet();
                java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(2));
                request.sendResponseHeaders(200, -1);
            }
        });
        server.start();
        try (var client = HttpClients.custom().disableAutomaticRetries().disableRedirectHandling().build()) {
            var credentials = new DirectionalServiceCredentials(new MockEnvironment()
                    .withProperty("CMS_SVC_BOOKING_TO_CINEMA_TOKEN", "booking-fixture")
                    .withProperty("CMS_SVC_CINEMA_TO_BOOKING_TOKEN", "cinema-fixture"));
            var transport = new BookingCoordinationTransport(client, credentials);
            try {
                var origin = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
                var id = UUID.randomUUID();
                assertEquals(BookingCoordinationTransport.Failure.BUDGET_EXHAUSTED,
                        transport.query(origin, id, id, System.nanoTime()).failure());
                assertEquals(0, calls.get());
                long start = System.nanoTime();
                assertEquals(BookingCoordinationTransport.Failure.TIMEOUT,
                        transport.query(origin, id, id, start + TimeUnit.MILLISECONDS.toNanos(800)).failure());
                assertTrue(System.nanoTime() - start < TimeUnit.MILLISECONDS.toNanos(1500));
                assertEquals(1, calls.get());
                assertTrue(budget.get() > 0 && budget.get() <= 700);
            } finally {
                transport.stop();
            }
        } finally {
            server.stop(0);
        }
    }
}
