package cms.cinema.showtime;

import cms.cinema.web.CinemaRequestException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class ShowtimeDraft {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final JdbcTemplate jdbc;

    ShowtimeDraft(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    AdminShowtimeQuery.Item create(long movieId, long roomId, LocalDateTime start, long price) {
        var movies = jdbc.query("""
                SELECT is_visible,release_date,duration_minutes FROM movies WHERE id=? FOR UPDATE
                """, (row, index) -> new Movie(row.getBoolean(1), row.getObject(2, LocalDate.class), row.getInt(3)), movieId);
        if (movies.isEmpty() || !movies.getFirst().visible()) {
            throw new CinemaRequestException(422, "CS_SHOWTIME_INVALID_MOVIE_REFERENCE");
        }
        var movie = movies.getFirst();
        var rooms = jdbc.query("""
                SELECT row_count,column_count,has_showtime_history FROM screening_rooms WHERE id=? FOR UPDATE
                """, (row, index) -> new Room(row.getInt(1), row.getInt(2), row.getBoolean(3)), roomId);
        if (rooms.isEmpty()) {
            throw new CinemaRequestException(422, "CS_SHOWTIME_INVALID_ROOM_REFERENCE");
        }
        var room = rooms.getFirst();
        if (!ShowtimePublication.layoutMatches(jdbc, roomId, room.rows(), room.columns())
                || (!room.history() && Boolean.TRUE.equals(jdbc.queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM showtimes WHERE room_id=?)", Boolean.class, roomId)))) {
            throw new CinemaRequestException(500, "CS_SHOWTIME_INCONSISTENT");
        }
        var end = start.plusMinutes(movie.duration());
        if (end.getYear() > 9999) {
            throw new CinemaRequestException(422, "CS_SHOWTIME_START_TIME_INVALID");
        }
        var startDay = start.atOffset(ZoneOffset.UTC).atZoneSameInstant(BUSINESS_ZONE).toLocalDate();
        if (startDay.isBefore(movie.release())) {
            throw new CinemaRequestException(422, "CS_SHOWTIME_BEFORE_RELEASE_DATE");
        }
        boolean overlaps = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM showtimes WHERE room_id=?
                    AND status IN ('DRAFT','PUBLISHED') AND start_time<? AND end_time>?)
                """, Boolean.class, roomId, end, start));
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        if (!start.isAfter(now)) {
            throw new CinemaRequestException(422, "CS_SHOWTIME_START_TIME_INVALID");
        }
        if (overlaps) {
            throw new CinemaRequestException(409, "CS_SHOWTIME_SCHEDULE_CONFLICT");
        }
        var key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO showtimes (movie_id,room_id,start_time,end_time,ticket_price,created_at,updated_at)
                    VALUES (?,?,?,?,?,?,?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, movieId);
            statement.setLong(2, roomId);
            statement.setObject(3, start);
            statement.setObject(4, end);
            statement.setLong(5, price);
            statement.setObject(6, now);
            statement.setObject(7, now);
            return statement;
        }, key);
        if (!room.history()) {
            jdbc.update("UPDATE screening_rooms SET has_showtime_history=TRUE,updated_at=? WHERE id=?", now, roomId);
        }
        return jdbc.queryForObject("""
                SELECT s.*,m.title,r.name AS room_name,NULL AS operation_type FROM showtimes s
                JOIN movies m ON m.id=s.movie_id JOIN screening_rooms r ON r.id=s.room_id WHERE s.id=?
                """, AdminShowtimeQuery::row, key.getKey().longValue());
    }

    private record Movie(boolean visible, LocalDate release, int duration) {}
    private record Room(int rows, int columns, boolean history) {}
}
