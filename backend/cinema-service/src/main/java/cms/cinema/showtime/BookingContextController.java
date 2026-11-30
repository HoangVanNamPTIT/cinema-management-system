package cms.cinema.showtime;

import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.transaction.TransactionException;
import org.springframework.dao.DataAccessException;
import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.security.CinemaInternalSecurity;
import cms.cinema.web.CinemaInput;
import cms.cinema.web.CinemaRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
class BookingContextController {
    private final JdbcTemplate jdbc;
    private final CreateDatabaseDeadline database;
    private final CinemaHttpProblems problems;

    BookingContextController(JdbcTemplate jdbc, CreateDatabaseDeadline database, CinemaHttpProblems problems) {
        this.jdbc = jdbc;
        this.database = database;
        this.problems = problems;
    }

    @GetMapping("/internal/v1/showtimes/{showtimeId}/booking-context")
    ResponseEntity<Context> context(@PathVariable("showtimeId") long id, HttpServletRequest request) {
        CinemaInput.requirePositiveId(id);
        if (!(request.getAttribute(CinemaInternalSecurity.DEADLINE) instanceof Long deadline)
                || deadline - System.nanoTime() <= 0) {
            throw new CinemaRequestException(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
        Context context = database.execute(deadline, () -> jdbc.query("""
                SELECT s.*, m.title, m.is_visible, r.name AS room_name, r.row_count, r.column_count,
                       r.has_showtime_history, p.id AS physical_id, p.`row_number`, p.column_number, p.seat_code,
                       UTC_TIMESTAMP(6) AS decision_time
                FROM showtimes s JOIN movies m ON m.id=s.movie_id
                JOIN screening_rooms r ON r.id=s.room_id
                LEFT JOIN physical_seats p ON p.room_id=r.id
                WHERE s.id=? ORDER BY p.`row_number`,p.column_number
                """, row -> {
                    if (!row.next()) {
                        throw new CinemaRequestException(404, "CS_SHOWTIME_NOT_FOUND");
                    }
                    if (!row.getBoolean("has_showtime_history")) {
                        throw new CinemaRequestException(500, "CS_SHOWTIME_INCONSISTENT");
                    }
                    var start = row.getObject("start_time", LocalDateTime.class).toInstant(ZoneOffset.UTC);
                    var end = row.getObject("end_time", LocalDateTime.class).toInstant(ZoneOffset.UTC);
                    var now = row.getObject("decision_time", LocalDateTime.class).toInstant(ZoneOffset.UTC);
                    String status = row.getString("status");
                    boolean visible = row.getBoolean("is_visible");
                    int rows = row.getInt("row_count");
                    int columns = row.getInt("column_count");
                    var seats = new ArrayList<Seat>();
                    var result = new Context(id, row.getLong("schedule_version"), status, row.getLong("movie_id"),
                            row.getLong("room_id"), start, row.getLong("ticket_price"), row.getString("title"),
                            visible, row.getString("room_name"), end, rows, columns,
                            visible && "PUBLISHED".equals(status) && "IDLE".equals(row.getString("guard_state"))
                                    && now.isBefore(start.minusSeconds(300)), seats);
                    do {
                        long physicalId = row.getLong("physical_id");
                        int r = seats.size() / columns + 1;
                        int c = seats.size() % columns + 1;
                        String code = Character.toString('A' + r - 1) + c;
                        if (physicalId < 1 || row.getInt("row_number") != r || row.getInt("column_number") != c
                                || !code.equals(row.getString("seat_code"))) {
                            throw invalidLayout();
                        }
                        seats.add(new Seat(physicalId, r, c, code));
                    } while (row.next());
                    if (seats.size() != rows * columns) {
                        throw invalidLayout();
                    }
                    return result;
                }, id));
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(context);
    }

    private static CinemaRequestException invalidLayout() {
        return new CinemaRequestException(500, "CS_ROOM_LAYOUT_INCONSISTENT");
    }

    @ExceptionHandler({DataAccessException.class,
            TransactionException.class})
    void unavailable(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, 503, "SYS_DEPENDENCY_UNAVAILABLE");
    }

    record Seat(long physicalSeatId, int rowNumber, int columnNumber, String seatCode) {}
    record Context(long showtimeId, long scheduleVersion, String status, long movieId, long roomId, Instant startTime,
                   long ticketPrice, String movieTitle, boolean movieVisible, String roomName, Instant endTime,
                   int rowCount, int columnCount, boolean bookingEligible, List<Seat> physicalSeats) {}
}
