package cms.booking.payment;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookingPaymentOutcome {
    private final JdbcTemplate jdbc;

    BookingPaymentOutcome(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    void apply(PaymentRemote.Context context, PaymentRemote.Observation observation) {
        String terminal = switch (observation.kind()) {
            case SUCCESS -> "SUCCESS";
            case FAILED -> "FAILED";
            default -> throw new IllegalArgumentException("Expected terminal payment observation");
        };
        if (observation.transactionId() == null || observation.completedAt() == null
                || !terminal.equals(context.simulationOutcome())) {
            throw new IllegalArgumentException("Invalid terminal payment context");
        }
        long orderId = context.orderId();
        long showtimeId = jdbc.queryForObject("SELECT showtime_id FROM booking_orders WHERE id=?", Long.class, orderId);
        String control = jdbc.queryForObject("""
                SELECT control_state FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, String.class, showtimeId);
        var order = jdbc.queryForObject("""
                SELECT status, user_id, total_amount, seat_count, expires_at
                FROM booking_orders WHERE id=? FOR UPDATE
                """, (row, index) -> new Order(row.getString("status"), row.getLong("user_id"),
                row.getLong("total_amount"), row.getInt("seat_count"),
                row.getObject("expires_at", LocalDateTime.class)), orderId);
        String attemptId = context.paymentAttemptId().toString();
        var attempt = jdbc.queryForObject("""
                SELECT status, payment_transaction_id, amount, simulation_outcome, accepted_at
                FROM payment_attempts WHERE id=? AND order_id=? FOR UPDATE
                """, (row, index) -> new Attempt(row.getString("status"), row.getString("payment_transaction_id"),
                row.getLong("amount"), row.getString("simulation_outcome"),
                row.getObject("accepted_at", LocalDateTime.class)), attemptId, orderId);
        String transaction = observation.transactionId().toString();
        if (order.owner() != context.userId() || order.amount() != context.amount()
                || attempt.amount() != context.amount() || !terminal.equals(attempt.outcome())
                || !attempt.accepted().toInstant(ZoneOffset.UTC).equals(context.bookingAcceptedAt())
                || (attempt.transaction() != null && !transaction.equals(attempt.transaction()))) {
            throw new IllegalStateException("Stored Booking payment context differs");
        }
        if (!"PROCESSING".equals(attempt.status())) {
            if (terminal.equals(attempt.status()) && transaction.equals(attempt.transaction())) {
                return;
            }
            throw new IllegalStateException("Stored Booking payment outcome differs");
        }
        if (!"PAYMENT_PROCESSING".equals(order.status())) {
            throw new IllegalStateException("Processing attempt has no processing order");
        }
        var seats = jdbc.query("""
                SELECT s.id, s.status, s.current_order_id
                FROM booking_items i JOIN showtime_seats s ON s.id=i.showtime_seat_id AND s.showtime_id=i.showtime_id
                WHERE i.order_id=? AND i.showtime_id=? ORDER BY s.id FOR UPDATE
                """, (row, index) -> new Seat(row.getLong("id"), row.getString("status"),
                row.getObject("current_order_id", Long.class)), orderId, showtimeId);
        if (seats.size() != order.seatCount() || seats.stream().anyMatch(
                seat -> !"HELD".equals(seat.status()) || seat.owner() == null || seat.owner() != orderId)) {
            throw new IllegalStateException("Processing order has no matching held seats");
        }
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        boolean success = "SUCCESS".equals(terminal);
        boolean cancelled = !success && ("CANCELLATION_BLOCKED".equals(control) || "CANCELLED".equals(control));
        boolean expired = !success && !cancelled && !now.isBefore(order.expiry());
        if (success || cancelled || expired) {
            for (var seat : seats) {
                requireOne(jdbc.update("""
                        UPDATE showtime_seats SET status=?, current_order_id=?, updated_at=? WHERE id=?
                        """, success ? "BOOKED" : "AVAILABLE", success ? orderId : null, now, seat.id()));
            }
        }
        String state = success ? "CONFIRMED" : cancelled ? "CANCELLED" : expired ? "EXPIRED" : "PENDING_PAYMENT";
        requireOne(jdbc.update("""
                UPDATE booking_orders SET status=?, confirmed_at=?, cancelled_at=?, expired_at=?,
                    cancellation_reason=?, updated_at=? WHERE id=?
                """, state, success ? now : null, cancelled ? now : null, expired ? now : null,
                cancelled ? "SHOWTIME_CANCELLED" : null, now, orderId));
        if (success) {
            requireOne(jdbc.update("INSERT INTO tickets (order_id,ticket_code,issued_at) VALUES (?,?,?)",
                    orderId, UUID.randomUUID().toString(), now));
        }
        requireOne(jdbc.update("""
                UPDATE payment_attempts SET status=?, payment_transaction_id=?, resolved_at=?,
                    next_reconciliation_at=NULL, updated_at=? WHERE id=?
                """, terminal, transaction, now, now, attemptId));
    }

    private static void requireOne(int rows) {
        if (rows != 1) {
            throw new IllegalStateException("Locked Booking payment row was not written");
        }
    }

    private record Order(String status, long owner, long amount, int seatCount, LocalDateTime expiry) {}
    private record Attempt(String status, String transaction, long amount, String outcome, LocalDateTime accepted) {}
    private record Seat(long id, String status, Long owner) {}
}
