package cms.payment.query;

import cms.payment.security.PaymentHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
class PaymentQueryController {
    private static final Pattern UUID = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    private static final String SELECT = """
            SELECT id, order_id, amount, status, accepted_at, completed_at, user_id,
                   payment_attempt_id, simulation_outcome, booking_accepted_at
            FROM payment_transactions
            """;
    private final JdbcTemplate jdbc;
    private final PaymentHttpProblems problems;

    PaymentQueryController(JdbcTemplate jdbc, PaymentHttpProblems problems) {
        this.jdbc = jdbc;
        this.problems = problems;
    }

    @GetMapping("/api/v1/payment-transactions/{transactionId}")
    ResponseEntity<Personal> personal(@PathVariable("transactionId") String id,
            @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
        requireUuid(id);
        var matches = jdbc.query(SELECT + " WHERE id=? AND user_id=?", PaymentQueryController::read,
                id, Long.parseLong(jwt.getSubject()));
        var item = found(matches);
        return response(new Personal(item.id(), item.orderId(), item.amount(), item.status(),
                item.acceptedAt(), item.completedAt()), request);
    }

    @GetMapping("/api/v1/admin/payment-transactions/{transactionId}")
    ResponseEntity<Admin> detail(@PathVariable("transactionId") String id, HttpServletRequest request) {
        requireUuid(id);
        return response(found(jdbc.query(SELECT + " WHERE id=?", PaymentQueryController::read, id)), request);
    }

    @GetMapping("/api/v1/admin/payment-transactions")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    ResponseEntity<Page> list(@RequestParam(name = "page", required = false) String pageValue,
            @RequestParam(name = "size", required = false) String sizeValue,
            @RequestParam(name = "sort", required = false) String sort, HttpServletRequest request) {
        long page;
        int size;
        try {
            page = Long.parseLong(decimalOrDefault(pageValue, "0"));
            size = Integer.parseInt(decimalOrDefault(sizeValue, "20"));
        } catch (NumberFormatException failure) {
            throw new QueryFailure(400, "SYS_INVALID_REQUEST");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw invalid();
        }
        String order = switch (sort == null ? "acceptedAt,desc" : sort) {
            case "acceptedAt,asc" -> "accepted_at ASC, id ASC";
            case "acceptedAt,desc" -> "accepted_at DESC, id DESC";
            default -> throw invalid();
        };
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM payment_transactions", Long.class);
        long pages = Math.ceilDiv(total, size);
        var rows = page >= pages ? List.<Admin>of()
                : jdbc.query(SELECT + " ORDER BY " + order + " LIMIT ? OFFSET ?",
                        PaymentQueryController::read, size, Math.multiplyExact(page, size));
        return response(new Page(rows, page, size, total, pages), request);
    }

    private static String decimalOrDefault(String value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (!value.matches("-?[0-9]+")) {
            throw new QueryFailure(400, "SYS_INVALID_REQUEST");
        }
        return value;
    }

    private <T> ResponseEntity<T> response(T value, HttpServletRequest request) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(value);
    }

    private static Admin found(List<Admin> matches) {
        if (matches.isEmpty()) {
            throw new QueryFailure(404, "PS_TRANSACTION_NOT_FOUND");
        }
        return matches.getFirst();
    }

    private static void requireUuid(String id) {
        if (!UUID.matcher(id).matches()) {
            throw invalid();
        }
    }

    private static QueryFailure invalid() {
        return new QueryFailure(400, "SYS_VALIDATION_FAILED");
    }

    private static Admin read(ResultSet row, int index) throws SQLException {
        return new Admin(row.getString("id"), row.getLong("order_id"), row.getLong("amount"), row.getString("status"),
                instant(row, "accepted_at"), instant(row, "completed_at"), row.getLong("user_id"),
                row.getString("payment_attempt_id"), row.getString("simulation_outcome"), instant(row, "booking_accepted_at"));
    }

    private static Instant instant(ResultSet row, String field) throws SQLException {
        var value = row.getObject(field, LocalDateTime.class);
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    @ExceptionHandler(QueryFailure.class)
    void rejected(QueryFailure failure, HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, failure.status, failure.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    void binding(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(DataAccessException.class)
    void unavailable(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 500, "SYS_INTERNAL_ERROR");
    }

    private static final class QueryFailure extends RuntimeException {
        private final int status;

        private QueryFailure(int status, String code) {
            super(code);
            this.status = status;
        }
    }

    record Personal(String id, long orderId, long amount, String status, Instant acceptedAt, Instant completedAt) {}
    record Admin(String id, long orderId, long amount, String status, Instant acceptedAt, Instant completedAt,
                 long userId, String paymentAttemptId, String simulationOutcome, Instant bookingAcceptedAt) {}
    record Page(List<Admin> content, long page, int size, long totalElements, long totalPages) {}
}
