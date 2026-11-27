package cms.booking.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "showtime_booking_controls")
public class ShowtimeBookingControl {
    protected ShowtimeBookingControl() {
    }

    @Id
    @Column(name = "showtime_id")
    private Long showtimeId;

    @Column(name = "schedule_version", nullable = false)
    private Long scheduleVersion;

    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "start_time")
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "inventory_initialized", nullable = false)
    private Boolean inventoryInitialized;

    @Column(name = "control_state", nullable = false, length = 30)
    private String controlState;

    @Column(name = "highest_fencing_token", nullable = false)
    private Long highestFencingToken;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "active_operation_id", length = 36)
    private UUID activeOperationId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "cancellation_operation_id", length = 36)
    private UUID cancellationOperationId;

    @Column(name = "cancellation_blocked_at")
    private Instant cancellationBlockedAt;

    @Column(name = "cancellation_finalized_at")
    private Instant cancellationFinalizedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
