package cms.booking.payment;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookingPaymentAdmission {
    private static final Pattern KEY = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    private final JdbcTemplate jdbc;

    BookingPaymentAdmission(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    Admission admit(long orderId, long ownerId, String key, String simulation) {
        if (key == null || !KEY.matcher(key).matches()
                || !("SUCCESS".equals(simulation) || "FAILED".equals(simulation))) {
            throw new Rejected(400, "SYS_VALIDATION_FAILED");
        }
        var owned = jdbc.queryForList("SELECT showtime_id FROM booking_orders WHERE id=? AND user_id=?",
                Long.class, orderId, ownerId);
        if (owned.isEmpty()) {
            throw new Rejected(404, "BK_ORDER_NOT_FOUND");
        }
        long showtimeId = owned.getFirst();
        var control = jdbc.query("""
                SELECT control_state, start_time, schedule_version, inventory_initialized
                FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, (row, index) -> new Control(row.getString("control_state"),
                row.getObject("start_time", LocalDateTime.class), row.getLong("schedule_version"),
                row.getBoolean("inventory_initialized")), showtimeId).getFirst();
        var orders = jdbc.query("""
                SELECT status, expires_at, total_amount, seat_count, schedule_version
                FROM booking_orders WHERE id=? AND user_id=? AND showtime_id=? FOR UPDATE
                """, (row, index) -> new Order(row.getString("status"),
                row.getObject("expires_at", LocalDateTime.class), row.getLong("total_amount"),
                row.getInt("seat_count"), row.getLong("schedule_version")), orderId, ownerId, showtimeId);
        if (orders.isEmpty()) {
            throw new Rejected(404, "BK_ORDER_NOT_FOUND");
        }
        var order = orders.getFirst();

        var replay = jdbc.query("""
                SELECT id, amount, simulation_outcome, status, payment_transaction_id, accepted_at
                FROM payment_attempts WHERE order_id=? AND idempotency_key=?
                """, (row, index) -> new Admission(false, new PaymentRemote.Context(
                UUID.fromString(row.getString("id")), orderId, ownerId, row.getLong("amount"),
                row.getString("simulation_outcome"), row.getObject("accepted_at", LocalDateTime.class).toInstant(ZoneOffset.UTC)),
                row.getString("status"), row.getString("payment_transaction_id")), orderId, key);
        if (!replay.isEmpty()) {
            var existing = replay.getFirst();
            if (!existing.context().simulationOutcome().equals(simulation)
                    || existing.context().amount() != order.amount()) {
                throw new Rejected(409, "BK_PAYMENT_CONTEXT_MISMATCH");
            }
            return existing;
        }
        var reserved = jdbc.queryForList("SELECT status FROM payment_attempts WHERE reserved_order_key=?",
                String.class, orderId);
        if (reserved.contains("PROCESSING")) {
            throw new Rejected(409, "BK_PAYMENT_IN_PROGRESS");
        }
        if (!reserved.isEmpty() || !"PENDING_PAYMENT".equals(order.status()) || !"OPEN".equals(control.state())
                || !control.initialized() || control.start() == null || control.version() != order.version()) {
            throw invalidState();
        }
        var seats = jdbc.query("""
                SELECT s.status, s.current_order_id
                FROM booking_items i JOIN showtime_seats s ON s.id=i.showtime_seat_id AND s.showtime_id=i.showtime_id
                WHERE i.order_id=? AND i.showtime_id=? ORDER BY s.id FOR UPDATE
                """, (row, index) -> new Seat(row.getString("status"), row.getObject("current_order_id", Long.class)),
                orderId, showtimeId);
        if (seats.size() != order.seatCount()
                || seats.stream().anyMatch(seat -> !"HELD".equals(seat.status())
                        || seat.owner() == null || seat.owner() != orderId)) {
            throw invalidState();
        }
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)",
                (row, index) -> row.getObject(1, LocalDateTime.class));
        if (!now.isBefore(order.expiry()) || !now.isBefore(control.start())) {
            throw invalidState();
        }
        var attempt = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO payment_attempts
                    (id,order_id,idempotency_key,amount,simulation_outcome,accepted_at,
                     next_reconciliation_at,created_at,updated_at)
                VALUES (?,?,?,?,?,?,TIMESTAMPADD(SECOND,5,?),?,?)
                """, attempt.toString(), orderId, key, order.amount(), simulation, now, now, now, now);
        int changed = jdbc.update("""
                UPDATE booking_orders SET status='PAYMENT_PROCESSING', updated_at=?
                WHERE id=? AND status='PENDING_PAYMENT'
                """, now, orderId);
        if (changed != 1) {
            throw new IllegalStateException("Locked booking order did not transition");
        }
        return new Admission(true, new PaymentRemote.Context(attempt, orderId, ownerId, order.amount(), simulation,
                now.toInstant(ZoneOffset.UTC)), "PROCESSING", null);
    }

    private static Rejected invalidState() {
        return new Rejected(409, "BK_ORDER_INVALID_STATE");
    }

    private record Order(String status, LocalDateTime expiry, long amount, int seatCount, long version) {}
    private record Control(String state, LocalDateTime start, long version, boolean initialized) {}
    private record Seat(String status, Long owner) {}

    record Admission(boolean created, PaymentRemote.Context context, String status, String paymentTransactionId) {}

    static final class Rejected extends RuntimeException {
        private final int status;

        Rejected(int status, String code) {
            super(code);
            this.status = status;
        }

        int status() {
            return status;
        }
    }
}
