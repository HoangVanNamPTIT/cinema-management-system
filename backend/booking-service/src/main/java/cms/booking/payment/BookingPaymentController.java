package cms.booking.payment;

import cms.booking.security.BookingHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.JsonNode;

@RestController
class BookingPaymentController {
    private final BookingPaymentAdmission admission;
    private final BookingPaymentRecovery recovery;
    private final BookingHttpProblems problems;
    private final JdbcTemplate jdbc;
    private final URI origin;

    BookingPaymentController(BookingPaymentAdmission admission, BookingPaymentRecovery recovery,
            BookingHttpProblems problems, JdbcTemplate jdbc, @Value("${CMS_BOOKING_PAYMENT_URL}") URI origin) {
        this.admission = admission;
        this.recovery = recovery;
        this.problems = problems;
        this.jdbc = jdbc;
        this.origin = origin;
    }

    @PostMapping(path = "/api/v1/booking-orders/{orderId}/payments", consumes = "application/json")
    ResponseEntity<AttemptView> initiate(@PathVariable("orderId") long orderId, @AuthenticationPrincipal Jwt jwt,
            @RequestBody JsonNode body, HttpServletRequest request) {
        long deadline = PaymentTransport.workflowDeadline();
        String correlation = problems.correlationId(request);
        var keys = Collections.list(request.getHeaders("Idempotency-Key"));
        if (keys.size() != 1) {
            throw new BookingPaymentAdmission.Rejected(400, "SYS_INVALID_REQUEST");
        }
        var simulation = body.get("simulationOutcome");
        if (orderId < 1 || !body.isObject() || body.size() != 1 || simulation == null || !simulation.isString()) {
            throw new BookingPaymentAdmission.Rejected(400, "SYS_VALIDATION_FAILED");
        }
        var admitted = admission.admit(orderId, Long.parseLong(jwt.getSubject()), keys.getFirst(), simulation.asString());
        if (admitted.created()) {
            recovery.executeInitial(origin, admitted.context(), UUID.fromString(correlation), deadline);
        }
        var attempt = jdbc.queryForObject("""
                SELECT a.id,a.order_id,a.status,o.status AS order_status,a.amount,a.payment_transaction_id,
                       a.accepted_at,a.resolved_at
                FROM payment_attempts a JOIN booking_orders o ON o.id=a.order_id
                WHERE a.id=?
                """, (row, index) -> {
                    var resolved = row.getObject("resolved_at", LocalDateTime.class);
                    return new AttemptView(row.getString("id"), row.getLong("order_id"), row.getString("status"),
                            row.getString("order_status"), row.getLong("amount"), row.getString("payment_transaction_id"),
                            row.getObject("accepted_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                            resolved == null ? null : resolved.toInstant(ZoneOffset.UTC));
                }, admitted.context().paymentAttemptId().toString());
        return ResponseEntity.status("PROCESSING".equals(attempt.status()) ? 202 : 200)
                .header("X-Correlation-ID", correlation).body(attempt);
    }

    @ExceptionHandler(BookingPaymentAdmission.Rejected.class)
    void rejected(BookingPaymentAdmission.Rejected failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, failure.status(), failure.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    void invalid(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupported(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    @ExceptionHandler({TransactionException.class, DataAccessException.class})
    void unknown(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    record AttemptView(String paymentAttemptId, long orderId, String status, String orderStatus, long amount,
                       String paymentTransactionId, Instant acceptedAt, Instant resolvedAt) {}
}
