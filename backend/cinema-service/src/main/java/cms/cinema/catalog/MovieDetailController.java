package cms.cinema.catalog;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MovieDetailController {
    private final MovieDetailService movies;
    private final CinemaHttpProblems problems;

    MovieDetailController(MovieDetailService movies, CinemaHttpProblems problems) {
        this.movies = movies;
        this.problems = problems;
    }

    @GetMapping("/api/v1/movies/{movieId}")
    ResponseEntity<MovieDetailService.PublicMovie> publicDetail(
            @PathVariable("movieId") long id, HttpServletRequest request) {
        CinemaInput.requirePositiveId(id);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request))
                .body(movies.detail(id, false).publicView());
    }

    @GetMapping("/api/v1/admin/movies/{movieId}")
    ResponseEntity<MovieDetailService.AdminMovie> adminDetail(
            @PathVariable("movieId") long id, HttpServletRequest request) {
        CinemaInput.requirePositiveId(id);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(movies.detail(id, true));
    }
}
