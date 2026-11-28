package cms.cinema.catalog;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/admin/genres")
class GenreController {
    private final GenreService genres;
    private final CinemaHttpProblems problems;

    GenreController(GenreService genres, CinemaHttpProblems problems) {
        this.genres = genres;
        this.problems = problems;
    }

    @GetMapping
    ResponseEntity<List<GenreService.GenreView>> list(HttpServletRequest request) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(genres.list());
    }

    @PostMapping(consumes = "application/json")
    ResponseEntity<GenreService.GenreView> create(@RequestBody JsonNode body, HttpServletRequest request) {
        CinemaInput.requireFieldCount(body, 1);
        var genre = genres.create(CinemaInput.name(body.get("name")));
        return ResponseEntity.status(201).header("X-Correlation-ID", problems.correlationId(request)).body(genre);
    }
}
