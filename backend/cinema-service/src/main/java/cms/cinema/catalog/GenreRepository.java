package cms.cinema.catalog;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface GenreRepository extends JpaRepository<Genre, Long> {
    List<Genre> findAllByOrderByIdAsc();
}
