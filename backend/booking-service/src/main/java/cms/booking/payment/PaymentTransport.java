package cms.booking.payment;

import cms.booking.security.DirectionalServiceCredentials;
import jakarta.annotation.PreDestroy;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;

@Component
public class PaymentTransport implements AutoCloseable {
    private static final String PATH = "/internal/v1/payment-transactions";
    private final CloseableHttpClient client;
    private final DirectionalServiceCredentials credentials;
    private final java.util.concurrent.ExecutorService calls = Executors.newVirtualThreadPerTaskExecutor();

    public PaymentTransport(CloseableHttpClient client, DirectionalServiceCredentials credentials) {
        this.client = client;
        this.credentials = credentials;
    }

    static long workflowDeadline() {
        return System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
    }

    Reply execute(URI origin, String json, UUID correlation, long deadline) {
        return exchange(origin.resolve(PATH), "POST", json, correlation, deadline, 2000);
    }

    Reply query(URI origin, UUID attempt, UUID correlation, long deadline) {
        return exchange(origin.resolve(PATH + "/by-attempt/" + attempt), "GET", null, correlation, deadline, 1000);
    }

    public Reply cinemaContext(URI origin, long showtimeId, UUID correlation, long deadline) {
        return exchange(origin.resolve("/internal/v1/showtimes/" + showtimeId + "/booking-context"),
                "GET", null, correlation, deadline, 1000, credentials.bookingToCinema(), 131_072);
    }

    public Reply cinemaCreateStatus(URI origin, UUID operation, UUID correlation, long deadline) {
        return exchange(origin.resolve("/internal/v1/coordination-operations/" + operation), "GET",
                null, correlation, deadline, 1000, credentials.bookingToCinema(), 16_384);
    }

    public Reply cinemaCreateSubmit(URI origin, long showtimeId, String body, UUID correlation, long deadline) {
        return exchange(origin.resolve("/internal/v1/showtimes/" + showtimeId + "/booking-operations"), "POST",
                body, correlation, deadline, 1000, credentials.bookingToCinema(), 16_384);
    }

    private Reply exchange(URI endpoint, String method, String json, UUID correlation, long deadline, int cap) {
        return exchange(endpoint, method, json, correlation, deadline, cap, credentials.bookingToPayment(), 16_384);
    }

    private Reply exchange(URI endpoint, String method, String json, UUID correlation, long deadline, int cap,
            String token, int maxBody) {
        if (!("https".equalsIgnoreCase(endpoint.getScheme()) || "http".equalsIgnoreCase(endpoint.getScheme()))
                || endpoint.getHost() == null || endpoint.getUserInfo() != null) {
            throw new IllegalArgumentException("Invalid Payment service origin");
        }
        long now = System.nanoTime();
        long budget = Math.min(cap, TimeUnit.NANOSECONDS.toMillis(deadline - now - TimeUnit.MILLISECONDS.toNanos(100)));
        if (budget < 1) {
            return Reply.failed(Failure.BUDGET_EXHAUSTED);
        }
        long callDeadline = now + TimeUnit.MILLISECONDS.toNanos(budget);
        var request = new HttpUriRequestBase(method, endpoint);
        request.setHeader("X-Service-Token", token);
        request.setHeader("X-Correlation-ID", correlation.toString());
        request.setHeader("Accept", "application/json, application/problem+json");
        request.setConfig(RequestConfig.custom().setConnectionRequestTimeout(Timeout.ofMilliseconds(budget))
                .setResponseTimeout(Timeout.ofMilliseconds(budget)).build());
        if (json != null) {
            request.setEntity(new StringEntity(json, ContentType.APPLICATION_JSON));
        }

        var task = calls.submit(() -> {
            long remaining = TimeUnit.NANOSECONDS.toMillis(callDeadline - System.nanoTime());
            if (remaining < 1) {
                return Reply.failed(Failure.BUDGET_EXHAUSTED);
            }
            request.setHeader("X-Workflow-Budget-Ms", Long.toString(remaining));
            return client.execute(request, response -> {
                var entity = response.getEntity();
                byte[] bytes = entity == null ? new byte[0] : entity.getContent().readNBytes(maxBody + 1);
                if (bytes.length > maxBody) {
                    request.cancel();
                    return Reply.failed(Failure.INVALID_RESPONSE);
                }
                return new Reply(response.getCode(), new String(bytes, StandardCharsets.UTF_8), null);
            });
        });
        try {
            return task.get(Math.max(0, callDeadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (TimeoutException failure) {
            return Reply.failed(Failure.TIMEOUT);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            return Reply.failed(Failure.CONNECTION_ERROR);
        } catch (ExecutionException failure) {
            return Reply.failed(failure.getCause() instanceof java.net.SocketTimeoutException
                    ? Failure.TIMEOUT : Failure.CONNECTION_ERROR);
        } finally {
            if (!task.isDone()) {
                request.cancel();
                task.cancel(true);
            }
        }
    }

    @PreDestroy
    void stop() {
        calls.shutdownNow();
    }

    @Override
    public void close() {
        stop();
    }

    public enum Failure { BUDGET_EXHAUSTED, TIMEOUT, CONNECTION_ERROR, INVALID_RESPONSE }

    public record Reply(int status, String body, Failure failure) {
        static Reply failed(Failure failure) {
            return new Reply(0, "", failure);
        }

        @Override
        public String toString() {
            return "Payment reply status=" + status + " failure=" + failure;
        }
    }
}
