package cms.payment.transaction;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PaymentOutcome {
    private final JdbcTemplate jdbc;

    PaymentOutcome(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    Optional<PaymentTransaction.Status> complete(UUID transactionId) {
        return complete(transactionId, false);
    }

    @Transactional
    void completeDue(UUID transactionId) {
        complete(transactionId, true);
    }

    @Transactional
    void deferDue(UUID transactionId) {
        jdbc.update("""
                UPDATE payment_transactions
                SET last_processing_at=UTC_TIMESTAMP(6),
                    next_processing_at=TIMESTAMPADD(SECOND, CASE processing_count
                        WHEN 0 THEN 5 WHEN 1 THEN 10 WHEN 2 THEN 20 ELSE 30 END, UTC_TIMESTAMP(6)),
                    processing_count=LEAST(CAST(processing_count AS SIGNED)+1,2147483647),
                    updated_at=UTC_TIMESTAMP(6)
                WHERE id=? AND status='PENDING' AND next_processing_at <= UTC_TIMESTAMP(6)
                """, transactionId.toString());
    }

    private Optional<PaymentTransaction.Status> complete(UUID transactionId, boolean dueOnly) {
        String id = transactionId.toString();
        String predicate = dueOnly ? " AND status='PENDING' AND next_processing_at <= UTC_TIMESTAMP(6)" : "";
        var rows = jdbc.query("""
                SELECT status, simulation_outcome
                FROM payment_transactions
                WHERE id = ?
                """ + predicate + " FOR UPDATE", (row, index) -> new LockedPayment(
                PaymentTransaction.Status.valueOf(row.getString("status")),
                PaymentTransaction.Outcome.valueOf(row.getString("simulation_outcome"))), id);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        var payment = rows.getFirst();
        if (payment.status() != PaymentTransaction.Status.PENDING) {
            return Optional.of(payment.status());
        }
        var terminal = switch (payment.outcome()) {
            case SUCCESS -> PaymentTransaction.Status.SUCCESS;
            case FAILED -> PaymentTransaction.Status.FAILED;
        };
        int changed = jdbc.update("""
                UPDATE payment_transactions
                SET status = ?, completed_at = UTC_TIMESTAMP(6), updated_at = UTC_TIMESTAMP(6),
                    next_processing_at = NULL
                WHERE id = ? AND status = 'PENDING'
                """, terminal.name(), id);
        if (changed != 1) {
            throw new IllegalStateException("Locked payment did not transition");
        }
        return Optional.of(terminal);
    }

    private record LockedPayment(PaymentTransaction.Status status, PaymentTransaction.Outcome outcome) {}
}
