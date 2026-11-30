package cms.cinema.showtime;

import cms.cinema.web.CinemaRequestException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class ShowtimePublication {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    ShowtimePublication(JdbcTemplate jdbc, NamedParameterJdbcTemplate named) {
        this.jdbc = jdbc;
        this.named = named;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    AdminShowtimeQuery.Item publish(long id) {
        var keys = jdbc.query("SELECT movie_id,room_id FROM showtimes WHERE id=?",
                (row, index) -> new Keys(row.getLong(1), row.getLong(2)), id);
        if (keys.isEmpty()) {
            throw new CinemaRequestException(404, "CS_SHOWTIME_NOT_FOUND");
        }
        var key = keys.getFirst();
        var movie = jdbc.queryForObject("SELECT is_visible,release_date,duration_minutes FROM movies WHERE id=? FOR UPDATE",
                (row, index) -> new Movie(row.getBoolean(1), row.getDate(2).toLocalDate(), row.getInt(3)), key.movie());
        var room = jdbc.queryForObject("SELECT row_count,column_count,has_showtime_history FROM screening_rooms WHERE id=? FOR UPDATE",
                (row, index) -> new Room(row.getInt(1),row.getInt(2),row.getBoolean(3)),key.room());
        var show = jdbc.queryForObject("""
                SELECT movie_id,room_id,status,guard_state,start_time,end_time
                FROM showtimes WHERE id=? FOR UPDATE
                """, (row,index) -> new Show(new Keys(row.getLong(1),row.getLong(2)),row.getString(3),row.getString(4),
                row.getObject(5,LocalDateTime.class),row.getObject(6,LocalDateTime.class)),id);
        if (!key.equals(show.keys()) || !"IDLE".equals(show.guard())) {
            throw conflict("CS_COORDINATION_GUARD_BUSY");
        }
        if ("PUBLISHED".equals(show.status())) {
            return view(id);
        }
        if (!"DRAFT".equals(show.status())) {
            throw conflict("CS_SHOWTIME_INVALID_STATE");
        }
        if (!movie.visible()) {
            throw conflict("CS_SHOWTIME_MOVIE_HIDDEN");
        }
        var startDay = show.start().atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate();
        if (startDay.isBefore(movie.release())) {
            throw new CinemaRequestException(422,"CS_SHOWTIME_BEFORE_RELEASE_DATE");
        }
        if (!room.history() || !layoutMatches(jdbc, key.room(), room.rows(), room.columns())
                || !show.end().equals(show.start().plusMinutes(movie.duration()))) {
            throw inconsistent();
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM showtimes WHERE room_id=? AND id<>?
                    AND status IN ('DRAFT','PUBLISHED') AND start_time<? AND end_time>?)
                """, Boolean.class,key.room(),id,show.end(),show.start()))) {
            throw conflict("CS_SHOWTIME_SCHEDULE_CONFLICT");
        }
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)",(row,index)->row.getObject(1,LocalDateTime.class));
        if (!show.start().isAfter(now)) {
            throw conflict("CS_SHOWTIME_ALREADY_STARTED");
        }
        jdbc.update("UPDATE showtimes SET status='PUBLISHED',published_at=?,updated_at=? WHERE id=?",now,now,id);
        return view(id);
    }

    static boolean layoutMatches(JdbcTemplate jdbc, long room, int rows, int columns) {
        var seats = jdbc.query("""
                SELECT `row_number`,column_number,seat_code FROM physical_seats WHERE room_id=?
                ORDER BY `row_number`,column_number
                """, (row, index) -> new Seat(row.getInt(1), row.getInt(2), row.getString(3)), room);
        if (seats.size() != rows * columns) {
            return false;
        }
        for (int index = 0; index < seats.size(); index++) {
            int row = index / columns + 1;
            int column = index % columns + 1;
            if (!seats.get(index).equals(new Seat(row, column, Character.toString('A' + row - 1) + column))) {
                return false;
            }
        }
        return true;
    }

    private AdminShowtimeQuery.Item view(long id) {
        return named.queryForObject("""
                SELECT s.*,m.title,r.name AS room_name,NULL AS operation_type FROM showtimes s
                JOIN movies m ON m.id=s.movie_id JOIN screening_rooms r ON r.id=s.room_id WHERE s.id=:id
                """, new MapSqlParameterSource("id",id), AdminShowtimeQuery::row);
    }

    private static CinemaRequestException conflict(String code) {
        return new CinemaRequestException(409,code);
    }

    private static CinemaRequestException inconsistent() {
        return new CinemaRequestException(500,"CS_SHOWTIME_INCONSISTENT");
    }

    private record Keys(long movie,long room) {}
    private record Room(int rows,int columns,boolean history) {}
    private record Movie(boolean visible,java.time.LocalDate release,int duration) {}
    private record Show(Keys keys,String status,String guard,LocalDateTime start,LocalDateTime end) {}
    private record Seat(int row,int column,String code) {}
}
