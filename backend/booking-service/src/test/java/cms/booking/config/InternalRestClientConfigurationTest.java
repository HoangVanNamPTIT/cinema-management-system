package cms.booking.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.web.client.RestClient;

class InternalRestClientConfigurationTest {
    @Test
    void doesNotRetryOrFollowRedirects() throws IOException {
        var unavailable = new AtomicInteger();
        var redirectTarget = new AtomicInteger();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/unavailable", exchange -> {
            unavailable.incrementAndGet();
            exchange.getResponseHeaders().set("Retry-After", "0");
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().set("Location", "/target");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/target", exchange -> {
            redirectTarget.incrementAndGet();
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        try (var context = new AnnotationConfigApplicationContext(InternalRestClientConfiguration.class)) {
            var builder = context.getBean("internalRestClientBuilder", RestClient.Builder.class);
            assertNotSame(builder, context.getBean("internalRestClientBuilder", RestClient.Builder.class));
            var client = builder.baseUrl("http://127.0.0.1:" + server.getAddress().getPort()).build();
            assertEquals(503, status(client, "/unavailable"));
            assertEquals(1, unavailable.get());
            assertEquals(302, status(client, "/redirect"));
            assertEquals(0, redirectTarget.get());
        } finally {
            server.stop(0);
        }
    }

    private static int status(RestClient client, String path) {
        return client.get().uri(path).exchange((request, response) -> response.getStatusCode().value());
    }
}
