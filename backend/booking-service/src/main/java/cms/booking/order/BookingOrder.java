package cms.booking.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "booking_orders")
public class BookingOrder {
    protected BookingOrder() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "showtime_id", nullable = false)
    private Long showtimeId;

    @Column(name = "schedule_version", nullable = false)
    private Long scheduleVersion;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "creation_operation_id", nullable = false, length = 36)
    private UUID creationOperationId;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "seat_count", nullable = false)
    private Integer seatCount;

    @Column(name = "unit_price", nullable = false)
    private Long unitPrice;

    @Column(name = "total_amount", nullable = false)
    private Long totalAmount;

    @Column(name = "movie_id", nullable = false)
    private Long movieId;

    @Column(name = "movie_title", nullable = false, length = 255)
    private String movieTitle;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "room_name", nullable = false, length = 100)
    private String roomName;

    @Column(name = "showtime_start", nullable = false)
    private Instant showtimeStart;

    @Column(name = "showtime_end", nullable = false)
    private Instant showtimeEnd;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "expired_at")
    private Instant expiredAt;

    @Column(name = "cancellation_reason", length = 30)
    private String cancellationReason;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
