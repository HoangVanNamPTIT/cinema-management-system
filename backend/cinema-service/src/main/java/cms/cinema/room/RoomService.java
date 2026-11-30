package cms.cinema.room;

import cms.cinema.web.CinemaInput;
import cms.cinema.web.CinemaRequestException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class RoomService {
    private final RoomRepository rooms;
    private final PhysicalSeatRepository seats;
    private final JdbcTemplate jdbc;

    RoomService(RoomRepository rooms, PhysicalSeatRepository seats, JdbcTemplate jdbc) {
        this.rooms = rooms;
        this.seats = seats;
        this.jdbc = jdbc;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    Room rename(long id, String name, int rows, int columns) {
        if (rows * columns > 500) {
            throw CinemaInput.invalid();
        }
        var locked = jdbc.query("""
                SELECT name,row_count,column_count,has_showtime_history,created_at,updated_at
                FROM screening_rooms WHERE id=? FOR UPDATE
                """, (row, index) -> new LockedRoom(new Room(id, row.getString(1), row.getInt(2), row.getInt(3),
                        row.getInt(2) * row.getInt(3), row.getObject(5, LocalDateTime.class).toInstant(ZoneOffset.UTC),
                        row.getObject(6, LocalDateTime.class).toInstant(ZoneOffset.UTC)), row.getBoolean(4)), id)
                .stream().findFirst().orElseThrow(() -> new CinemaRequestException(404, "CS_ROOM_NOT_FOUND"));
        var room = locked.room();
        if (!locked.history() && Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM showtimes WHERE room_id=?)", Boolean.class, id))) {
            throw new CinemaRequestException(500, "SYS_INTERNAL_ERROR");
        }
        if (room.rowCount() != rows || room.columnCount() != columns) {
            if (locked.history()) {
                throw new CinemaRequestException(409, "CS_ROOM_LAYOUT_CHANGE_BLOCKED");
            }
            // This operation is limited to renaming rooms without regenerating their layouts.
            throw CinemaInput.invalid();
        }
        if (room.name().equals(name)) {
            return room;
        }
        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        try {
            jdbc.update("UPDATE screening_rooms SET name=?,updated_at=? WHERE id=?",
                    name, LocalDateTime.ofInstant(now, ZoneOffset.UTC), id);
        } catch (DuplicateKeyException duplicate) {
            throw new CinemaRequestException(409, "CS_ROOM_NAME_ALREADY_EXISTS");
        }
        return new Room(id, name, rows, columns, room.totalSeats(), room.createdAt(), now);
    }

    @Transactional
    Room create(String name, int rows, int columns) {
        int count = Math.multiplyExact(rows, columns);
        if (count > 500) {
            throw CinemaInput.invalid();
        }
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        ScreeningRoom room;
        try {
            room = rooms.saveAndFlush(new ScreeningRoom(name, rows, columns, now));
        } catch (DataIntegrityViolationException failure) {
            if (failure.getCause() instanceof org.hibernate.exception.ConstraintViolationException constraint
                    && ("uq_screening_rooms_name".equals(constraint.getConstraintName())
                    || "screening_rooms.uq_screening_rooms_name".equals(constraint.getConstraintName()))) {
                throw new CinemaRequestException(409, "CS_ROOM_NAME_ALREADY_EXISTS");
            }
            throw failure;
        }
        var layout = new ArrayList<PhysicalSeat>(count);
        for (int row = 1; row <= rows; row++) {
            for (int column = 1; column <= columns; column++) {
                layout.add(new PhysicalSeat(room.id(), row, column));
            }
        }
        seats.saveAll(layout);
        return response(room);
    }

    @Transactional(readOnly = true)
    List<Room> list() {
        return rooms.findAllByOrderByIdAsc().stream().map(RoomService::response).toList();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Layout layout(long roomId) {
        var room = rooms.findById(roomId).orElseThrow(() -> new CinemaRequestException(404, "CS_ROOM_NOT_FOUND"));
        int count = Math.multiplyExact(room.rowCount(), room.columnCount());
        var layout = seats.findByRoomIdOrderByRowNumberAscColumnNumberAsc(roomId);
        if (layout.size() != count) {
            throw inconsistent();
        }
        var response = new ArrayList<Seat>(count);
        for (int index = 0; index < count; index++) {
            var seat = layout.get(index);
            int row = index / room.columnCount() + 1;
            int column = index % room.columnCount() + 1;
            if (seat.rowNumber() != row || seat.columnNumber() != column
                    || !PhysicalSeat.code(row, column).equals(seat.seatCode())) {
                throw inconsistent();
            }
            response.add(new Seat(seat.id(), roomId, row, column, seat.seatCode()));
        }
        return new Layout(roomId, room.name(), room.rowCount(), room.columnCount(), count, response);
    }

    private static CinemaRequestException inconsistent() {
        return new CinemaRequestException(500, "CS_ROOM_LAYOUT_INCONSISTENT");
    }

    private static Room response(ScreeningRoom room) {
        return new Room(room.id(), room.name(), room.rowCount(), room.columnCount(),
                Math.multiplyExact(room.rowCount(), room.columnCount()), room.createdAt(), room.updatedAt());
    }

    record Room(long id, String name, int rowCount, int columnCount, int totalSeats,
                Instant createdAt, Instant updatedAt) {}
    private record LockedRoom(Room room, boolean history) {}
    record Seat(long id, long roomId, int rowNumber, int columnNumber, String seatCode) {}
    record Layout(long roomId, String roomName, int rowCount, int columnCount, int totalSeats, List<Seat> seats) {}
}
