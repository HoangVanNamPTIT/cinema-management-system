package cms.booking.payment;

import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class BookingPaymentWorker {
    private static final Logger LOG = LoggerFactory.getLogger(BookingPaymentWorker.class);
    private final BookingPaymentRecovery recovery;
    private final BookingHoldRelease holds;
    private final URI origin;

    BookingPaymentWorker(BookingPaymentRecovery recovery, BookingHoldRelease holds,
            @Value("${CMS_BOOKING_PAYMENT_URL}") URI origin) {
        this.origin = origin;
        this.recovery = recovery;
        this.holds = holds;
    }

    @Scheduled(fixedDelay = 5000)
    void expireDue() {
        for (long id : holds.due()) {
            try {
                holds.expire(id);
            } catch (RuntimeException failure) {
                LOG.warn("Booking expiry did not finish ({})", failure.getClass().getSimpleName());
            }
        }
    }

    @Scheduled(fixedDelay = 5000)
    void reconcileDue() {
        long deadline = PaymentTransport.workflowDeadline();
        for (UUID attempt : recovery.dueAttempts()) {
            if (deadline - System.nanoTime() <= 100_000_000) {
                break;
            }
            try {
                recovery.reconcile(origin, attempt, UUID.randomUUID(), deadline);
            } catch (RuntimeException failure) {
                LOG.warn("Booking payment reconciliation could not finish ({})", failure.getClass().getSimpleName());
            }
        }
    }
}
