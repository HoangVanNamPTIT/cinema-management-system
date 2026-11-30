package cms.booking.inventory;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import cms.booking.payment.PaymentTransport;
import cms.booking.security.BookingHttpProblems;
import cms.booking.security.DirectionalServiceCredentials;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import tools.jackson.databind.json.JsonMapper;

class BookingInventoryBreakerTest {
    @Test
    void opensAfterTechnicalFailuresAndClosesAfterThreeBusinessProbes() throws Exception {
        var calls = new AtomicInteger();
        var healthy = new AtomicBoolean();
        var validHeaders = new AtomicBoolean(true);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/v1/showtimes/1/booking-context", request -> {
            try (request) {
                calls.incrementAndGet();
                var headers = request.getRequestHeaders();
                int budget = Integer.parseInt(headers.getFirst("X-Workflow-Budget-Ms"));
                if (!"booking-fixture".equals(headers.getFirst("X-Service-Token"))
                        || headers.containsKey("Authorization") || budget < 1 || budget > 1000) {
                    validHeaders.set(false);
                }
                var body = "{\"status\":404,\"code\":\"CS_SHOWTIME_NOT_FOUND\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                request.sendResponseHeaders(healthy.get() ? 404 : 503, body.length);
                request.getResponseBody().write(body);
            }
        });
        server.start();
        try (var client = HttpClients.custom().disableAutomaticRetries().disableRedirectHandling().build()) {
            var credentials = new DirectionalServiceCredentials(new MockEnvironment()
                    .withProperty("CMS_SVC_BOOKING_TO_CINEMA_TOKEN", "booking-fixture")
                    .withProperty("CMS_SVC_CINEMA_TO_BOOKING_TOKEN", "cinema-fixture")
                    .withProperty("CMS_SVC_BOOKING_TO_PAYMENT_TOKEN", "payment-fixture"));
            try (var transport = new PaymentTransport(client, credentials)) {
                var problems = mock(BookingHttpProblems.class);
                var request = new MockHttpServletRequest();
                org.mockito.Mockito.when(problems.correlationId(request)).thenReturn(UUID.randomUUID().toString());
                var registry = CircuitBreakerRegistry.ofDefaults();
                var controller = new BookingInventoryController(mock(InventoryInitialization.class), transport,
                        mock(JdbcTemplate.class), JsonMapper.builder().build(), problems, new CinemaCircuit(registry),
                        mock(CreateDatabaseDeadline.class), "http://127.0.0.1:" + server.getAddress().getPort());
                for (int i = 0; i < 6; i++) {
                    assertCode(controller, request, "SYS_DEPENDENCY_UNAVAILABLE");
                }
                assertEquals(5, calls.get());
                var breaker = registry.find("CB01").orElseThrow();
                assertEquals(1, breaker.getMetrics().getNumberOfNotPermittedCalls());
                Thread.sleep(10_100);
                healthy.set(true);
                for (int i = 0; i < 3; i++) {
                    assertCode(controller, request, "BK_SHOWTIME_NOT_FOUND");
                }
                healthy.set(false);
                assertCode(controller, request, "SYS_DEPENDENCY_UNAVAILABLE");
                assertCode(controller, request, "SYS_DEPENDENCY_UNAVAILABLE");
                assertEquals(10, calls.get());
                org.junit.jupiter.api.Assertions.assertTrue(validHeaders.get());
            }
        } finally {
            server.stop(0);
        }
    }

    private static void assertCode(BookingInventoryController controller, MockHttpServletRequest request, String code) {
        assertEquals(code, assertThrows(BookingInventoryController.Problem.class,
                () -> controller.layout(1, request)).getMessage());
    }
}
