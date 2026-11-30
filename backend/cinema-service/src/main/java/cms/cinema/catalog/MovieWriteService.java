package cms.cinema.catalog;

import cms.cinema.web.CinemaRequestException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class MovieWriteService {
    private final JdbcTemplate jdbc;
    private final MovieDetailService reads;

    MovieWriteService(JdbcTemplate jdbc, MovieDetailService reads) {
        this.jdbc = jdbc;
        this.reads = reads;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    MovieDetailService.AdminMovie create(Input input) {
        var key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO movies(title,description,duration_minutes,release_date,poster_url,created_at,updated_at)
                    VALUES (?,?,?,?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, input.title());
            statement.setString(2, input.description());
            statement.setInt(3, input.duration());
            statement.setObject(4, input.release());
            statement.setString(5, input.poster());
            return statement;
        }, key);
        long id = key.getKey().longValue();
        lockGenres(input.genres());
        addGenres(id, input.genres());
        return reads.detail(id, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    MovieDetailService.AdminMovie update(long id, Input input) {
        var current = jdbc.query("SELECT duration_minutes FROM movies WHERE id=? FOR UPDATE",
                (row, index) -> row.getInt(1), id);
        if (current.isEmpty()) {
            throw new CinemaRequestException(404, "CS_MOVIE_NOT_FOUND");
        }
        var old = jdbc.queryForList("SELECT genre_id FROM movie_genres WHERE movie_id=? ORDER BY genre_id",
                Long.class, id);
        var all = new TreeSet<>(old);
        all.addAll(input.genres());
        lockGenres(all);
        var conflicts = jdbc.queryForObject("""
                SELECT COUNT(*), COUNT(CASE WHEN DATE(start_time + INTERVAL 7 HOUR) < ? THEN 1 END)
                FROM showtimes WHERE movie_id=? AND status IN ('DRAFT','PUBLISHED') AND end_time>UTC_TIMESTAMP(6)
                """, (row, index) -> new Conflicts(row.getLong(1), row.getLong(2)), input.release(), id);
        if (current.getFirst() != input.duration() && conflicts.unfinished() > 0) {
            throw new CinemaRequestException(409, "CS_MOVIE_DURATION_CHANGE_BLOCKED");
        }
        if (conflicts.beforeRelease() > 0) {
            throw new CinemaRequestException(409, "CS_MOVIE_RELEASE_DATE_CONFLICT");
        }
        jdbc.update("""
                UPDATE movies SET title=?,description=?,duration_minutes=?,release_date=?,poster_url=?,
                    updated_at=UTC_TIMESTAMP(6) WHERE id=?
                """, input.title(), input.description(), input.duration(), input.release(), input.poster(), id);
        for (long genre : old) {
            if (!input.genres().contains(genre)) {
                jdbc.update("DELETE FROM movie_genres WHERE movie_id=? AND genre_id=?", id, genre);
            }
        }
        addGenres(id, input.genres().stream().filter(genre -> !old.contains(genre)).toList());
        return reads.detail(id, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    MovieDetailService.AdminMovie hide(long id) {
        var visible = jdbc.query("SELECT is_visible FROM movies WHERE id=? FOR UPDATE",
                (row, index) -> row.getBoolean(1), id);
        if (visible.isEmpty()) {
            throw new CinemaRequestException(404, "CS_MOVIE_NOT_FOUND");
        }
        if (visible.getFirst()) {
            if (Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS(SELECT 1 FROM showtimes WHERE movie_id=?
                        AND status IN ('DRAFT','PUBLISHED') AND start_time>UTC_TIMESTAMP(6))
                    """, Boolean.class, id))) {
                throw new CinemaRequestException(409, "CS_MOVIE_HAS_FUTURE_SHOWTIMES");
            }
            jdbc.update("UPDATE movies SET is_visible=FALSE,updated_at=UTC_TIMESTAMP(6) WHERE id=?", id);
        }
        return reads.detail(id, true);
    }

    private void lockGenres(Iterable<Long> genres) {
        for (long genre : genres) {
            if (jdbc.queryForList("SELECT id FROM genres WHERE id=? FOR UPDATE", Long.class, genre).isEmpty()) {
                throw new CinemaRequestException(422, "CS_INVALID_GENRE_REFERENCE");
            }
        }
    }

    private void addGenres(long id, List<Long> genres) {
        for (long genre : genres) {
            jdbc.update("INSERT INTO movie_genres(movie_id,genre_id) VALUES (?,?)", id, genre);
        }
    }

    record Input(String title, String description, int duration, LocalDate release, String poster, List<Long> genres) {}
    private record Conflicts(long unfinished, long beforeRelease) {}
}
