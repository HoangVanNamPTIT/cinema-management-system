package cms.payment.transaction;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class PaymentPendingWorker {
    private static final Logger LOG = LoggerFactory.getLogger(PaymentPendingWorker.class);
    private final JdbcTemplate jdbc;
    private final PaymentOutcome outcome;

    PaymentPendingWorker(JdbcTemplate jdbc, PaymentOutcome outcome) {
        this.jdbc = jdbc;
        this.outcome = outcome;
    }

    @Scheduled(fixedDelay = 5000)
    void processDue() {
        var due = jdbc.query("""
                SELECT id FROM payment_transactions WHERE status='PENDING' AND next_processing_at <= UTC_TIMESTAMP(6)
                ORDER BY next_processing_at,id LIMIT 20
                """, (row, index) -> UUID.fromString(row.getString("id")));
        for (UUID id : due) {
            try {
                outcome.completeDue(id);
            } catch (RuntimeException failure) {
                LOG.warn("Pending payment completion did not finish ({})", failure.getClass().getSimpleName());
                outcome.deferDue(id);
            }
        }
    }
}
