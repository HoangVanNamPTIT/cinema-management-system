package cms.cinema.catalog;

import cms.cinema.web.CinemaRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class MovieDetailService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final JdbcTemplate jdbc;

    MovieDetailService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    AdminMovie detail(long id, boolean admin) {
        Instant evaluation = Instant.now().truncatedTo(ChronoUnit.MICROS);
        var movies = jdbc.query("""
                SELECT m.id, m.title, m.duration_minutes, m.release_date, m.poster_url, m.description, m.is_visible,
                       m.created_at, m.updated_at,
                       CASE WHEN NOT m.is_visible THEN NULL
                            WHEN m.release_date > ? THEN 'COMING_SOON'
                            WHEN EXISTS (SELECT 1 FROM showtimes s WHERE s.movie_id=m.id
                                         AND s.status='PUBLISHED' AND s.end_time > ?) THEN 'NOW_SHOWING'
                            ELSE NULL END AS classification
                FROM movies m
                WHERE m.id=? AND (? OR m.is_visible)
                """, MovieDetailService::readMovie, LocalDate.ofInstant(evaluation, BUSINESS_ZONE),
                LocalDateTime.ofInstant(evaluation, ZoneOffset.UTC), id, admin);
        if (movies.isEmpty()) {
            throw new CinemaRequestException(404, "CS_MOVIE_NOT_FOUND");
        }
        var genres = jdbc.query("""
                SELECT g.id, g.name FROM movie_genres mg JOIN genres g ON g.id=mg.genre_id
                WHERE mg.movie_id=? ORDER BY g.id
                """, (row, number) -> new GenreSummary(row.getLong("id"), row.getString("name")), id);
        if (genres.isEmpty()) {
            throw new CinemaRequestException(500, "SYS_INTERNAL_ERROR");
        }
        var movie = movies.getFirst();
        return new AdminMovie(movie.id(), movie.title(), movie.durationMinutes(), movie.releaseDate(), movie.posterUrl(),
                genres, movie.classification(), movie.description(), movie.isVisible(), movie.createdAt(), movie.updatedAt());
    }

    private static AdminMovie readMovie(ResultSet row, int index) throws SQLException {
        return new AdminMovie(row.getLong("id"), row.getString("title"), row.getInt("duration_minutes"),
                row.getObject("release_date", LocalDate.class), row.getString("poster_url"), List.of(),
                row.getString("classification"), row.getString("description"), row.getBoolean("is_visible"),
                row.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC),
                row.getObject("updated_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));
    }

    record GenreSummary(long id, String name) {}

    record PublicMovie(long id, String title, int durationMinutes, LocalDate releaseDate, String posterUrl,
                       List<GenreSummary> genres, String classification, String description) {}

    record AdminMovie(long id, String title, int durationMinutes, LocalDate releaseDate, String posterUrl,
                      List<GenreSummary> genres, String classification, String description, boolean isVisible,
                      Instant createdAt, Instant updatedAt) {
        PublicMovie publicView() {
            return new PublicMovie(id, title, durationMinutes, releaseDate, posterUrl, genres, classification, description);
        }
    }
}
