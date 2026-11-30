package cms.booking.payment;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
class BookingPaymentRecovery {
    private final JdbcTemplate jdbc;
    private final PaymentRemote remote;
    private final BookingPaymentOutcome outcome;
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    BookingPaymentRecovery(JdbcTemplate jdbc, PaymentRemote remote, BookingPaymentOutcome outcome) {
        this.jdbc = jdbc;
        this.remote = remote;
        this.outcome = outcome;
    }

    List<UUID> dueAttempts() {
        return jdbc.query("""
                SELECT id FROM payment_attempts
                WHERE status='PROCESSING' AND next_reconciliation_at <= UTC_TIMESTAMP(6)
                ORDER BY next_reconciliation_at, id LIMIT 10
                """, (row, index) -> UUID.fromString(row.getString("id")));
    }

    void executeInitial(URI origin, PaymentRemote.Context context, UUID correlation, long deadline) {
        UUID id = context.paymentAttemptId();
        if (inFlight.add(id)) {
            try {
                applyOrRecord(context, remote.execute(origin, context, correlation, deadline));
            } finally {
                inFlight.remove(id);
            }
        }
    }

    void reconcile(URI origin, UUID attemptId, UUID correlation, long deadline) {
        if (inFlight.add(attemptId)) {
            try {
                reconcileClaimed(origin, attemptId, correlation, deadline);
            } finally {
                inFlight.remove(attemptId);
            }
        }
    }

    private void reconcileClaimed(URI origin, UUID attemptId, UUID correlation, long deadline) {
        var snapshot = read(attemptId);
        if (snapshot == null) {
            return;
        }
        var observed = remote.query(origin, snapshot.context(), snapshot.knownTransaction(), correlation, deadline);
        if (observed.kind() == PaymentRemote.Kind.NOT_FOUND) {
            var fresh = read(attemptId);
            if (fresh == null) {
                return;
            }
            if (fresh.knownTransaction() == null && fresh.protectedOrder()
                    && fresh.context().equals(snapshot.context())) {
                observed = remote.execute(origin, fresh.context(), correlation, deadline);
            } else if (fresh.knownTransaction() != null || !fresh.context().equals(snapshot.context())) {
                observed = new PaymentRemote.Observation(PaymentRemote.Kind.CONTEXT_MISMATCH, null, null, null);
            }
        }
        applyOrRecord(snapshot.context(), observed);
    }

    private void applyOrRecord(PaymentRemote.Context context, PaymentRemote.Observation observed) {
        switch (observed.kind()) {
            case SUCCESS, FAILED -> outcome.apply(context, observed);
            default -> record(context.paymentAttemptId(), observed);
        }
    }

    private Snapshot read(UUID attemptId) {
        return jdbc.query("""
                SELECT a.id, a.order_id, o.user_id, a.amount, a.simulation_outcome, a.accepted_at,
                       a.payment_transaction_id,
                       (o.status='PAYMENT_PROCESSING' AND o.seat_count = (
                           SELECT COUNT(*) FROM booking_items i
                           JOIN showtime_seats s ON s.id=i.showtime_seat_id AND s.showtime_id=i.showtime_id
                           WHERE i.order_id=o.id AND s.status='HELD' AND s.current_order_id=o.id
                       )) AS protected_order
                FROM payment_attempts a JOIN booking_orders o ON o.id=a.order_id
                WHERE a.id=? AND a.status='PROCESSING'
                """, (row, index) -> {
                    String transaction = row.getString("payment_transaction_id");
                    return new Snapshot(new PaymentRemote.Context(UUID.fromString(row.getString("id")),
                            row.getLong("order_id"), row.getLong("user_id"), row.getLong("amount"),
                            row.getString("simulation_outcome"),
                            row.getObject("accepted_at", LocalDateTime.class).toInstant(ZoneOffset.UTC)),
                            transaction == null ? null : UUID.fromString(transaction), row.getBoolean("protected_order"));
                }, attemptId.toString()).stream().findFirst().orElse(null);
    }

    private void record(UUID attemptId, PaymentRemote.Observation observation) {
        String transaction = observation.transactionId() == null ? null : observation.transactionId().toString();
        jdbc.update("""
                UPDATE payment_attempts
                SET last_observation=CASE
                        WHEN payment_transaction_id IS NOT NULL AND ? IS NOT NULL AND payment_transaction_id <> ?
                            THEN 'CONTEXT_MISMATCH' ELSE ? END,
                    payment_transaction_id=COALESCE(payment_transaction_id, ?),
                    last_checked_at=UTC_TIMESTAMP(6),
                    next_reconciliation_at=TIMESTAMPADD(SECOND, CASE reconciliation_count
                        WHEN 0 THEN 5 WHEN 1 THEN 10 WHEN 2 THEN 20 ELSE 30 END, UTC_TIMESTAMP(6)),
                    reconciliation_count=LEAST(CAST(reconciliation_count AS SIGNED)+1,2147483647),
                    updated_at=UTC_TIMESTAMP(6)
                WHERE id=? AND status='PROCESSING'
                """, transaction, transaction, observation.kind().name(), transaction, attemptId.toString());
    }

    private record Snapshot(PaymentRemote.Context context, UUID knownTransaction, boolean protectedOrder) {}
}
