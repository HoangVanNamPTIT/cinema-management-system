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
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class MovieDetailService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String CLASSIFICATION = """
            CASE WHEN NOT m.is_visible THEN NULL
                 WHEN m.release_date > :day THEN 'COMING_SOON'
                 WHEN EXISTS (SELECT 1 FROM showtimes s WHERE s.movie_id=m.id
                              AND s.status='PUBLISHED' AND s.end_time > :evaluation) THEN 'NOW_SHOWING'
                 ELSE NULL END
            """;
    private final NamedParameterJdbcTemplate jdbc;

    MovieDetailService(JdbcTemplate jdbc) {
        this.jdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    AdminMovie detail(long id, boolean admin) {
        var movies = jdbc.query("SELECT m.*, " + CLASSIFICATION + " AS classification FROM movies m"
                + " WHERE m.id=:id AND (:admin OR m.is_visible)",
                evaluation().addValue("id", id).addValue("admin", admin), MovieDetailService::readMovie);
        if (movies.isEmpty()) {
            throw new CinemaRequestException(404, "CS_MOVIE_NOT_FOUND");
        }
        return withGenres(movies.getFirst(), genres(List.of(id)));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Page<AdminMovie> list(boolean admin, String keyword, String classification, Long genre, int page, int size,
            boolean descending) {
        long offset = (long) page * size;
        String pattern = keyword == null ? null : "%" + keyword.replace("!", "!!").replace("%", "!%")
                .replace("_", "!_") + "%";
        var params = evaluation().addValue("keyword", pattern).addValue("classification", classification)
                .addValue("genre", genre).addValue("size", size).addValue("offset", offset);
        String matches = """
                WITH classified AS (
                    SELECT m.*, %s AS classification FROM movies m
                    WHERE (:keyword IS NULL OR m.title LIKE
                           CONVERT(:keyword USING utf8mb4) COLLATE utf8mb4_0900_ai_ci ESCAPE '!')
                      AND (:genre IS NULL OR EXISTS (SELECT 1 FROM movie_genres g WHERE g.movie_id=m.id AND g.genre_id=:genre))
                ), matching AS (SELECT * FROM classified %s)
                """.formatted(CLASSIFICATION, admin ? "" :
                        "WHERE classification IS NOT NULL AND (:classification IS NULL OR classification=:classification)");
        long total = jdbc.queryForObject(matches + "SELECT COUNT(*) FROM matching", params, Long.class);
        if (total <= offset) {
            return new Page<>(List.of(), page, size, total, Math.ceilDiv(total, size));
        }
        var rows = jdbc.query(matches + "SELECT * FROM matching ORDER BY id " + (descending ? "DESC" : "ASC")
                + " LIMIT :size OFFSET :offset", params, MovieDetailService::readMovie);
        var genres = genres(rows.stream().map(AdminMovie::id).toList());
        return new Page<>(rows.stream().map(movie -> withGenres(movie, genres)).toList(),
                page, size, total, Math.ceilDiv(total, size));
    }

    private Map<Long, List<GenreSummary>> genres(List<Long> ids) {
        return jdbc.query("""
                SELECT mg.movie_id,g.id,g.name FROM movie_genres mg JOIN genres g ON g.id=mg.genre_id
                WHERE mg.movie_id IN (:ids) ORDER BY mg.movie_id,g.id
                """, new MapSqlParameterSource("ids", ids),
                (row, index) -> new GenreView(row.getLong(1), new GenreSummary(row.getLong(2), row.getString(3))))
                .stream().collect(Collectors.groupingBy(GenreView::movie,
                        Collectors.mapping(GenreView::genre, Collectors.toList())));
    }

    private static MapSqlParameterSource evaluation() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        return new MapSqlParameterSource("day", LocalDate.ofInstant(now, BUSINESS_ZONE))
                .addValue("evaluation", LocalDateTime.ofInstant(now, ZoneOffset.UTC));
    }

    private static AdminMovie withGenres(AdminMovie movie, Map<Long, List<GenreSummary>> byMovie) {
        var genres = byMovie.getOrDefault(movie.id(), List.of());
        if (genres.isEmpty()) {
            throw new CinemaRequestException(500, "SYS_INTERNAL_ERROR");
        }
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
    private record GenreView(long movie, GenreSummary genre) {}
    record Page<T>(List<T> content, int page, int size, long totalElements, long totalPages) {}
    record PublicSummary(long id, String title, int durationMinutes, LocalDate releaseDate, String posterUrl,
                         List<GenreSummary> genres, String classification) {}

    record PublicMovie(long id, String title, int durationMinutes, LocalDate releaseDate, String posterUrl,
                       List<GenreSummary> genres, String classification, String description) {}

    record AdminMovie(long id, String title, int durationMinutes, LocalDate releaseDate, String posterUrl,
                      List<GenreSummary> genres, String classification, String description, boolean isVisible,
                      Instant createdAt, Instant updatedAt) {
        PublicMovie publicView() {
            return new PublicMovie(id, title, durationMinutes, releaseDate, posterUrl, genres, classification, description);
        }
        PublicSummary publicSummary() {
            return new PublicSummary(id, title, durationMinutes, releaseDate, posterUrl, genres, classification);
        }
    }
}
