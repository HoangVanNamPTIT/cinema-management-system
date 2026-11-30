package cms.booking.coordination;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "booking_coordination_operations")
public class BookingCoordinationOperation {
    protected BookingCoordinationOperation() {
    }

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "operation_id", length = 36)
    private UUID operationId;

    @Column(name = "showtime_id", nullable = false)
    private Long showtimeId;

    @Column(name = "operation_type", nullable = false, length = 30)
    private String operationType;

    @Column(name = "schedule_version", nullable = false)
    private Long scheduleVersion;

    @Column(name = "fencing_token", nullable = false)
    private Long fencingToken;

    @Column(name = "operation_state", nullable = false, length = 30)
    private String operationState;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "operation_context", nullable = false)
    private JsonNode operationContext;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "terminal_result")
    private JsonNode terminalResult;

    @Column(name = "blocked_at")
    private Instant blockedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}
