package cms.cinema.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "movie_genres")
public class MovieGenre {
    @EmbeddedId
    private Key id;

    protected MovieGenre() {
    }

    @Embeddable
    public record Key(
            @Column(name = "movie_id") Long movieId,
            @Column(name = "genre_id") Long genreId) implements Serializable {
    }
}
