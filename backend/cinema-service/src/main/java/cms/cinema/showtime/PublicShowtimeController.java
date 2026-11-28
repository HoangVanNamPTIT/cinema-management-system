package cms.cinema.showtime;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class PublicShowtimeController {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final JdbcTemplate jdbc;
    private final CinemaHttpProblems problems;

    PublicShowtimeController(JdbcTemplate jdbc, CinemaHttpProblems problems) {
        this.jdbc = jdbc;
        this.problems = problems;
    }

    @GetMapping("/api/v1/showtimes")
    ResponseEntity<List<PublicShowtime>> list(@RequestParam("movieId") long movieId,
            @RequestParam("date") String dateValue,
            HttpServletRequest request) {
        CinemaInput.requirePositiveId(movieId);
        var evaluation = Instant.now().truncatedTo(ChronoUnit.MICROS);
        LocalDate date = parseDate(dateValue);
        if (date.isBefore(LocalDate.ofInstant(evaluation, BUSINESS_ZONE))) {
            return response(List.of(), request);
        }
        var start = LocalDateTime.ofInstant(date.atStartOfDay(BUSINESS_ZONE).toInstant(), ZoneOffset.UTC);
        var end = start.plusDays(1);
        var rows = jdbc.query("""
                SELECT s.id, s.movie_id, s.room_id, s.start_time, s.end_time, s.ticket_price,
                       m.title, r.name AS room_name
                FROM showtimes s
                JOIN movies m ON m.id = s.movie_id
                JOIN screening_rooms r ON r.id = s.room_id
                WHERE s.movie_id = ? AND m.is_visible AND s.status = 'PUBLISHED'
                  AND s.start_time > ? AND s.start_time >= ? AND s.start_time < ?
                ORDER BY s.start_time, s.id
                """, (row, index) -> {
                    var showStart = row.getObject("start_time", LocalDateTime.class).toInstant(ZoneOffset.UTC);
                    return new PublicShowtime(row.getLong("id"), row.getLong("movie_id"), row.getLong("room_id"),
                            showStart, row.getLong("ticket_price"), row.getString("title"), row.getString("room_name"),
                            row.getObject("end_time", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                            evaluation.isBefore(showStart.minusSeconds(300)));
                }, movieId, LocalDateTime.ofInstant(evaluation, ZoneOffset.UTC), start, end);
        return response(rows, request);
    }

    private static LocalDate parseDate(String value) {
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw CinemaInput.invalid();
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException failure) {
            throw CinemaInput.invalid();
        }
    }

    private ResponseEntity<List<PublicShowtime>> response(List<PublicShowtime> rows, HttpServletRequest request) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(rows);
    }

    record PublicShowtime(long id, long movieId, long roomId, Instant startTime, long ticketPrice,
                          String movieTitle, String roomName, Instant endTime, boolean bookingEligible) {}
}
