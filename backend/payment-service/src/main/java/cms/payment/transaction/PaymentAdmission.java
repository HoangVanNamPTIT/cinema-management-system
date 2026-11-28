package cms.payment.transaction;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class PaymentAdmission {
    private static final String SELECT = """
            SELECT id, payment_attempt_id, order_id, user_id, amount, simulation_outcome,
                   booking_accepted_at, status, accepted_at, completed_at
            FROM payment_transactions WHERE payment_attempt_id = ?
            """;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    PaymentAdmission(JdbcTemplate jdbc, PlatformTransactionManager manager) {
        this.jdbc = jdbc;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    Result admit(Context request) {
        try {
            return transaction.execute(scope -> {
                var existing = existing(request);
                if (existing != null) {
                    return existing;
                }
                jdbc.update("""
                        INSERT INTO payment_transactions
                            (id, payment_attempt_id, order_id, user_id, amount, simulation_outcome,
                             booking_accepted_at, accepted_at, next_processing_at, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, UTC_TIMESTAMP(6),
                                TIMESTAMPADD(SECOND, 5, UTC_TIMESTAMP(6)), UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
                        """, UUID.randomUUID().toString(), request.paymentAttemptId(), request.orderId(),
                        request.userId(), request.amount(), request.outcome().name(),
                        LocalDateTime.ofInstant(request.bookingAcceptedAt(), ZoneOffset.UTC));
                return existing(request);
            });
        } catch (DuplicateKeyException conflict) {
            return transaction.execute(scope -> {
                var existing = existing(request);
                if (existing != null) {
                    return existing;
                }
                var reserved = jdbc.queryForList(
                        "SELECT id FROM payment_transactions WHERE reserved_order_key = ?", String.class, request.orderId());
                if (!reserved.isEmpty()) {
                    throw new Rejected("PS_ORDER_PAYMENT_RESERVED");
                }
                throw conflict;
            });
        }
    }

    Result find(String attemptId) {
        return jdbc.query(SELECT, PaymentAdmission::read, attemptId).stream().findFirst().orElse(null);
    }

    private Result existing(Context request) {
        var result = find(request.paymentAttemptId());
        if (result != null && (result.orderId() != request.orderId()
                || result.userId() != request.userId() || result.amount() != request.amount()
                || result.simulationOutcome() != request.outcome()
                || !result.bookingAcceptedAt().equals(request.bookingAcceptedAt()))) {
            throw new Rejected("PS_PAYMENT_CONTEXT_MISMATCH");
        }
        return result;
    }

    private static Result read(ResultSet row, int index) throws SQLException {
        return new Result(row.getString("id"), row.getString("payment_attempt_id"), row.getLong("order_id"),
                row.getLong("user_id"), row.getLong("amount"),
                PaymentTransaction.Outcome.valueOf(row.getString("simulation_outcome")),
                instant(row, "booking_accepted_at"), PaymentTransaction.Status.valueOf(row.getString("status")),
                instant(row, "accepted_at"), instant(row, "completed_at"));
    }

    private static Instant instant(ResultSet row, String name) throws SQLException {
        var value = row.getObject(name, LocalDateTime.class);
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    record Context(String paymentAttemptId, long orderId, long userId, long amount,
                   PaymentTransaction.Outcome outcome, Instant bookingAcceptedAt) {}

    record Result(String paymentTransactionId, String paymentAttemptId, long orderId, long userId, long amount,
                  PaymentTransaction.Outcome simulationOutcome, Instant bookingAcceptedAt,
                  PaymentTransaction.Status status, Instant acceptedAt, Instant completedAt) {}

    static final class Rejected extends RuntimeException {
        Rejected(String code) {
            super(code);
        }
    }
}
