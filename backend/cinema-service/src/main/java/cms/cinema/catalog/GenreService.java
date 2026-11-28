package cms.cinema.catalog;

import cms.cinema.web.CinemaRequestException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class GenreService {
    private final GenreRepository genres;

    GenreService(GenreRepository genres) {
        this.genres = genres;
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
