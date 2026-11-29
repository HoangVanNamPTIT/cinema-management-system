package cms.cinema.catalog;

import cms.cinema.web.CinemaRequestException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Isolation;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class GenreService {
    private final GenreRepository genres;
    private final JdbcTemplate jdbc;

    GenreService(GenreRepository genres, JdbcTemplate jdbc) {
        this.genres = genres;
        this.jdbc = jdbc;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    GenreView update(long id, String name) {
        var current = locked(id);
        if (current.name().equals(name)) {
            return current;
        }
        var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        try {
            jdbc.update("UPDATE genres SET name=?,updated_at=? WHERE id=?",
                    name, LocalDateTime.ofInstant(now, ZoneOffset.UTC), id);
        } catch (DuplicateKeyException duplicate) {
            throw new CinemaRequestException(409, "CS_GENRE_NAME_ALREADY_EXISTS");
        }
        return new GenreView(id, name, current.createdAt(), now);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    void delete(long id) {
        locked(id);
        if (Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM movie_genres WHERE genre_id=?)", Boolean.class, id))) {
            throw new CinemaRequestException(409, "CS_GENRE_IN_USE");
        }
        jdbc.update("DELETE FROM genres WHERE id=?", id);
    }

    private GenreView locked(long id) {
        return jdbc.query("SELECT name,created_at,updated_at FROM genres WHERE id=? FOR UPDATE",
                (row, index) -> new GenreView(id, row.getString(1),
                        row.getObject(2, LocalDateTime.class).toInstant(ZoneOffset.UTC),
                        row.getObject(3, LocalDateTime.class).toInstant(ZoneOffset.UTC)), id)
                .stream().findFirst().orElseThrow(() -> new CinemaRequestException(404, "CS_GENRE_NOT_FOUND"));
    }

    @Transactional(readOnly = true)
    List<GenreView> list() {
        return genres.findAllByOrderByIdAsc().stream().map(GenreService::view).toList();
    }

    @Transactional
    GenreView create(String name) {
        try {
            return view(genres.saveAndFlush(new Genre(name, Instant.now().truncatedTo(ChronoUnit.MICROS))));
        } catch (DataIntegrityViolationException failure) {
            if (failure.getCause() instanceof ConstraintViolationException constraint
                    && ("uq_genres_name".equals(constraint.getConstraintName())
                    || "genres.uq_genres_name".equals(constraint.getConstraintName()))) {
                throw new CinemaRequestException(409, "CS_GENRE_NAME_ALREADY_EXISTS");
            }
            throw failure;
        }
    }

    private static GenreView view(Genre genre) {
        return new GenreView(genre.id(), genre.name(), genre.createdAt(), genre.updatedAt());
    }

    record GenreView(long id, String name, Instant createdAt, Instant updatedAt) {}
}
