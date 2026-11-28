package cms.booking.inventory;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class InventoryInitialization {
    private final JdbcTemplate jdbc;

    InventoryInitialization(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void initialize(Snapshot snapshot) {
        validate(snapshot);
        var controls = lock(snapshot.showtimeId());
        if (controls.isEmpty()) {
            jdbc.update("""
                    INSERT INTO showtime_booking_controls
                      (showtime_id,schedule_version,created_at,updated_at)
                    VALUES (?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, snapshot.showtimeId(), snapshot.version());
            controls = lock(snapshot.showtimeId());
        }
        var control = controls.getFirst();
        if (control.version() != snapshot.version()) {
            throw new BookingInventoryController.Problem(409, "BK_INVENTORY_VERSION_MISMATCH");
        }
        if (!"OPEN".equals(control.state())) {
            throw new BookingInventoryController.Problem(409, "BK_SHOWTIME_NOT_ELIGIBLE");
        }
        if (control.initialized()) {
            return;
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM showtime_seats WHERE showtime_id=?)
                    OR EXISTS(SELECT 1 FROM booking_orders WHERE showtime_id=?)
                """, Boolean.class, snapshot.showtimeId(), snapshot.showtimeId()))) {
            throw new BookingInventoryController.Problem(500, "BK_INVENTORY_INCONSISTENT");
        }
        jdbc.batchUpdate("""
                INSERT INTO showtime_seats (showtime_id,physical_seat_id,seat_code,
                    `row_number`,column_number,created_at,updated_at)
                VALUES (?,?,?,?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """, snapshot.seats(), snapshot.seats().size(), (statement, seat) -> {
                    statement.setLong(1, snapshot.showtimeId());
                    statement.setLong(2, seat.id());
                    statement.setString(3, seat.code());
                    statement.setInt(4, seat.row());
                    statement.setInt(5, seat.column());
                });
        jdbc.update("""
                UPDATE showtime_booking_controls SET inventory_initialized=TRUE,room_id=?,
                    start_time=?,end_time=?,updated_at=UTC_TIMESTAMP(6) WHERE showtime_id=?
                """, snapshot.roomId(), snapshot.start(), snapshot.end(), snapshot.showtimeId());
    }

    private List<Control> lock(long id) {
        return jdbc.query("""
                SELECT schedule_version,control_state,inventory_initialized
                FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, (row, index) -> new Control(row.getLong(1), row.getString(2), row.getBoolean(3)), id);
    }

    static void validate(Snapshot s) {
        if (s.showtimeId() < 1 || s.version() < 1 || s.roomId() < 1 || !s.end().isAfter(s.start())
                || s.rows() < 1 || s.rows() > 26 || s.columns() < 1 || s.columns() > 30
                || s.rows() * s.columns() > 500 || s.seats().size() != s.rows() * s.columns()) {
            throw new IllegalArgumentException("Invalid Cinema inventory snapshot");
        }
        var ids = new HashSet<Long>();
        for (int i = 0; i < s.seats().size(); i++) {
            var seat = s.seats().get(i);
            int row = i / s.columns() + 1;
            int column = i % s.columns() + 1;
            if (seat.id() < 1 || !ids.add(seat.id()) || seat.row() != row || seat.column() != column
                    || !(Character.toString('A' + row - 1) + column).equals(seat.code())) {
                throw new IllegalArgumentException("Invalid Cinema inventory seat");
            }
        }
    }

    record Snapshot(long showtimeId, long version, long roomId, LocalDateTime start, LocalDateTime end,
                    int rows, int columns, List<Seat> seats) {
        Snapshot {
            seats = List.copyOf(seats);
        }
    }
    record Seat(long id, int row, int column, String code) {}
    private record Control(long version, String state, boolean initialized) {}
}
