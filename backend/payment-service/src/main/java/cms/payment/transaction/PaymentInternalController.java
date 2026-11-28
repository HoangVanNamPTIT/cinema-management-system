package cms.payment.transaction;

import cms.payment.security.PaymentHttpProblems;
import cms.payment.security.PaymentInternalSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/internal/v1/payment-transactions")
class PaymentInternalController {
    private static final Pattern UUID_FORMAT = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    private static final Pattern UTC = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](\\.[0-9]{1,6})?Z");
    private final PaymentAdmission admission;
    private final PaymentOutcome outcome;
    private final PaymentHttpProblems problems;

    PaymentInternalController(PaymentAdmission admission, PaymentOutcome outcome, PaymentHttpProblems problems) {
        this.admission = admission;
        this.outcome = outcome;
        this.problems = problems;
    }

    @PostMapping(consumes = "application/json")
    ResponseEntity<PaymentAdmission.Result> execute(@RequestBody JsonNode body, HttpServletRequest request) {
        var context = context(body);
        requireTime(request);
        var result = admission.admit(context);
        if (result.status() == PaymentTransaction.Status.PENDING && hasTime(request)) {
            outcome.complete(UUID.fromString(result.transactionId()));
            result = find(context.paymentAttemptId());
        }
        int status = result.status() == PaymentTransaction.Status.PENDING ? 202 : 200;
        return ResponseEntity.status(status).header("X-Correlation-ID", problems.correlationId(request)).body(result);
    }

    @GetMapping("/by-attempt/{paymentAttemptId}")
    ResponseEntity<PaymentAdmission.Result> query(@PathVariable("paymentAttemptId") String id,
            HttpServletRequest request) {
        requireUuid(id);
        requireTime(request);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(find(id));
    }

    private PaymentAdmission.Result find(String id) {
        var result = admission.find(id);
        if (result == null) {
            throw new Problem(404, "PS_TRANSACTION_NOT_FOUND");
        }
        return result;
    }

    private static PaymentAdmission.Context context(JsonNode body) {
        if (body == null || !body.isObject() || body.size() != 6) {
            throw invalid();
        }
        String id = text(body.get("paymentAttemptId"));
        requireUuid(id);
        String time = text(body.get("bookingAcceptedAt"));
        if (!UTC.matcher(time).matches() || time.compareTo("1000") < 0) {
            throw invalid();
        }
        try {
            return new PaymentAdmission.Context(id, positive(body.get("orderId"), Long.MAX_VALUE),
                    positive(body.get("userId"), Long.MAX_VALUE), positive(body.get("amount"), 60_000_000),
                    PaymentTransaction.Outcome.valueOf(text(body.get("simulationOutcome"))), Instant.parse(time));
        } catch (IllegalArgumentException | DateTimeParseException failure) {
            throw invalid();
        }
    }

    private static String text(JsonNode value) {
        if (value == null || !value.isString()) {
            throw invalid();
        }
        return value.asString();
    }

    private static long positive(JsonNode value, long max) {
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()
                || value.asLong() < 1 || value.asLong() > max) {
            throw invalid();
        }
        return value.asLong();
    }

    private static void requireUuid(String value) {
        if (!UUID_FORMAT.matcher(value).matches()) {
            throw invalid();
        }
    }

    private static Problem invalid() {
        return new Problem(400, "SYS_VALIDATION_FAILED");
    }

    private static boolean hasTime(HttpServletRequest request) {
        return request.getAttribute(PaymentInternalSecurity.DEADLINE) instanceof Long deadline
                && deadline - System.nanoTime() > 0;
    }

    private static void requireTime(HttpServletRequest request) {
        if (!hasTime(request)) {
            throw new Problem(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
    }

    @ExceptionHandler(Problem.class)
    void problem(Problem failure, HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, failure.status, failure.getMessage());
    }

    @ExceptionHandler(PaymentAdmission.Rejected.class)
    void conflict(PaymentAdmission.Rejected failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, 409, failure.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    void unreadable(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupported(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    void database(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "POST".equals(request.getMethod())
                ? "SYS_OPERATION_OUTCOME_UNKNOWN" : "SYS_DEPENDENCY_UNAVAILABLE");
    }

    private static final class Problem extends RuntimeException {
        private final int status;

        Problem(int status, String code) {
            super(code);
            this.status = status;
        }
    }
}
