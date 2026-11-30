package cms.cinema.showtime;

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
@Table(name = "showtimes")
public class Showtime {
    protected Showtime() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "movie_id", nullable = false)
    private Long movieId;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "ticket_price", nullable = false)
    private Long ticketPrice;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "schedule_version", nullable = false)
    private Long scheduleVersion;

    @Column(name = "guard_state", nullable = false, length = 30)
    private String guardState;

    @Column(name = "fencing_token", nullable = false)
    private Long fencingToken;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "active_operation_id", length = 36)
    private UUID activeOperationId;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
