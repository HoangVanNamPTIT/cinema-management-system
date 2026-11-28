package cms.cinema.room;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "screening_rooms")
public class ScreeningRoom {
    protected ScreeningRoom() {
    }

    ScreeningRoom(String name, int rowCount, int columnCount, Instant now) {
        this.name = name;
        this.rowCount = rowCount;
        this.columnCount = columnCount;
        this.hasShowtimeHistory = false;
        this.createdAt = now;
        this.updatedAt = now;
    }

    long id() { return id; }
    String name() { return name; }
    int rowCount() { return rowCount; }
    int columnCount() { return columnCount; }
    Instant createdAt() { return createdAt; }
    Instant updatedAt() { return updatedAt; }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "row_count", nullable = false)
    private Integer rowCount;

    @Column(name = "column_count", nullable = false)
    private Integer columnCount;

    @Column(name = "has_showtime_history", nullable = false)
    private Boolean hasShowtimeHistory;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
