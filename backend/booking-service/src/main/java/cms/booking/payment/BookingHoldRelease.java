package cms.booking.payment;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookingHoldRelease {
    private final JdbcTemplate jdbc;

    BookingHoldRelease(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void cancel(long orderId, long owner) {
        release(orderId, owner);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void expire(long orderId) {
        release(orderId, null);
    }

    List<Long> due() {
        return jdbc.queryForList("""
                SELECT id FROM booking_orders WHERE status='PENDING_PAYMENT' AND expires_at <= UTC_TIMESTAMP(6)
                ORDER BY expires_at,id LIMIT 20
                """, Long.class);
    }

    private void release(long id, Long owner) {
        boolean cancel = owner != null;
        var located = jdbc.queryForList("""
                SELECT showtime_id FROM booking_orders WHERE id=? AND (? IS NULL OR user_id=?)
                """, Long.class, id, owner, owner);
        if (located.isEmpty()) {
            if (cancel) {
                throw new BookingPaymentAdmission.Rejected(404, "BK_ORDER_NOT_FOUND");
            }
            return;
        }
        long showtimeId = located.getFirst();
        String control = jdbc.queryForObject("""
                SELECT control_state FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, String.class, showtimeId);
        var order = jdbc.queryForObject("""
                SELECT status,cancellation_reason,expires_at,seat_count
                FROM booking_orders WHERE id=? FOR UPDATE
                """, (row, index) -> new Hold(row.getString("status"), row.getString("cancellation_reason"),
                row.getObject("expires_at", LocalDateTime.class), row.getInt("seat_count")), id);
        if (cancel && "CANCELLED".equals(order.status()) && "USER_CANCELLED".equals(order.reason())) {
            return;
        }
        if (!"PENDING_PAYMENT".equals(order.status()) || "CANCELLATION_BLOCKED".equals(control)
                || "CANCELLED".equals(control)
                || Boolean.TRUE.equals(jdbc.queryForObject("""
                        SELECT EXISTS(SELECT 1 FROM payment_attempts WHERE reserved_order_key=?)
                        """, Boolean.class, id))) {
            rejectCancel(cancel);
            return;
        }
        var seats = jdbc.query("""
                SELECT s.id,s.status,s.current_order_id
                FROM booking_items i JOIN showtime_seats s ON s.id=i.showtime_seat_id AND s.showtime_id=i.showtime_id
                WHERE i.order_id=? AND i.showtime_id=? ORDER BY s.id FOR UPDATE
                """, (row, index) -> new Seat(row.getLong("id"), row.getString("status"),
                row.getObject("current_order_id", Long.class)), id, showtimeId);
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        if (cancel != now.isBefore(order.expiresAt())) {
            rejectCancel(cancel);
            return;
        }
        if (seats.size() != order.seatCount() || seats.stream().anyMatch(
                seat -> !"HELD".equals(seat.status()) || seat.owner() == null || seat.owner() != id)) {
            throw new BookingPaymentAdmission.Rejected(500, "BK_INVENTORY_INCONSISTENT");
        }
        for (var seat : seats) {
            jdbc.update("UPDATE showtime_seats SET status='AVAILABLE',current_order_id=NULL,updated_at=? WHERE id=?",
                    now, seat.id());
        }
        jdbc.update("""
                UPDATE booking_orders SET status=?,cancelled_at=?,expired_at=?,cancellation_reason=?,updated_at=?
                WHERE id=?
                """, cancel ? "CANCELLED" : "EXPIRED", cancel ? now : null, cancel ? null : now,
                cancel ? "USER_CANCELLED" : null, now, id);
    }

    private static void rejectCancel(boolean cancel) {
        if (cancel) {
            throw new BookingPaymentAdmission.Rejected(409, "BK_ORDER_INVALID_STATE");
        }
    }

    private record Hold(String status, String reason, LocalDateTime expiresAt, int seatCount) {}
    private record Seat(long id, String status, Long owner) {}
}
