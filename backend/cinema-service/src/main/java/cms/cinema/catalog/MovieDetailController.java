package cms.cinema.catalog;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import cms.cinema.web.CinemaRequestException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
class MovieDetailController {
    private final MovieDetailService movies;
    private final CinemaHttpProblems problems;
    private final MovieWriteService writes;

    MovieDetailController(MovieDetailService movies, CinemaHttpProblems problems, MovieWriteService writes) {
        this.movies = movies;
        this.problems = problems;
        this.writes = writes;
    }

    @PostMapping(path = "/api/v1/admin/movies", consumes = "application/json")
    ResponseEntity<MovieDetailService.AdminMovie> create(@RequestBody JsonNode body, HttpServletRequest request) {
        return ResponseEntity.status(201).header("X-Correlation-ID", problems.correlationId(request))
                .body(writes.create(input(body, false)));
    }

    @PutMapping(path = "/api/v1/admin/movies/{movieId}", consumes = "application/json")
    ResponseEntity<MovieDetailService.AdminMovie> update(@PathVariable("movieId") long id, @RequestBody JsonNode body,
            HttpServletRequest request) {
        CinemaInput.requirePositiveId(id);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request))
                .body(writes.update(id, input(body, true)));
    }

    @PostMapping("/api/v1/admin/movies/{movieId}/hide")
    ResponseEntity<MovieDetailService.AdminMovie> hide(@PathVariable("movieId") long id, HttpServletRequest request)
            throws IOException {
        CinemaInput.requirePositiveId(id);
        if (request.getInputStream().read() != -1) {
            throw new CinemaRequestException(400, "SYS_INVALID_REQUEST");
        }
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(writes.hide(id));
    }

    private static MovieWriteService.Input input(JsonNode body, boolean update) {
        if (!body.isObject() || !Set.of("title", "description", "durationMinutes", "releaseDate",
                "posterUrl", "genreIds").containsAll(body.propertyNames()) || (update && body.size() != 6)) {
            throw CinemaInput.invalid();
        }
        var title = body.path("title");
        var duration = body.path("durationMinutes");
        var release = body.path("releaseDate");
        var ids = body.path("genreIds");
        if (!title.isString() || title.asString().isBlank() || title.asString().codePointCount(0, title.asString().length()) > 255
                || !release.isString() || !ids.isArray() || ids.isEmpty()) {
            throw CinemaInput.invalid();
        }
        var genres = new TreeSet<Long>();
        for (var genre : ids) {
            if (!genre.isIntegralNumber() || !genre.canConvertToLong() || genre.asLong() < 1
                    || !genres.add(genre.asLong())) {
                throw CinemaInput.invalid();
            }
        }
        String poster = nullableText(body.path("posterUrl"));
        if (poster != null && poster.codePointCount(0, poster.length()) > 1024) {
            throw CinemaInput.invalid();
        }
        var date = CinemaInput.date(release.asString());
        if (date.getYear() < 1000) {
            throw CinemaInput.invalid();
        }
        return new MovieWriteService.Input(title.asString(), nullableText(body.path("description")),
                CinemaInput.dimension(duration, 600), date, poster, java.util.List.copyOf(genres));
    }

    private static String nullableText(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (!node.isString()) {
            throw CinemaInput.invalid();
        }
        return node.asString();
    }

    @GetMapping("/api/v1/movies")
    ResponseEntity<MovieDetailService.Page<MovieDetailService.PublicSummary>> publicList(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "classification", required = false) Classification classification,
            @RequestParam(name = "genreId", required = false) Long genre,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "id,asc") String sort, HttpServletRequest request) {
        if (genre != null) {
            CinemaInput.requirePositiveId(genre);
        }
        var result = movies.list(false, keyword(keyword), classification == null ? null : classification.name(),
                genre, page, size, descending(page, size, sort));
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request))
                .body(new MovieDetailService.Page<>(result.content().stream()
                        .map(MovieDetailService.AdminMovie::publicSummary).toList(), page, size,
                        result.totalElements(), result.totalPages()));
    }

    @GetMapping("/api/v1/admin/movies")
    ResponseEntity<MovieDetailService.Page<MovieDetailService.AdminMovie>> adminList(
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "id,asc") String sort, HttpServletRequest request) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request))
                .body(movies.list(true, keyword(keyword), null, null, page, size, descending(page, size, sort)));
    }

    private static String keyword(String value) {
        String keyword = value == null ? "" : value.strip();
        if (keyword.codePointCount(0, keyword.length()) > 100) {
            throw CinemaInput.invalid();
        }
        return keyword.isEmpty() ? null : keyword;
    }

    private static boolean descending(int page, int size, String sort) {
        if (page < 0 || size < 1 || size > 100 || !("id,asc".equals(sort) || "id,desc".equals(sort))) {
            throw CinemaInput.invalid();
        }
        return "id,desc".equals(sort);
    }

    enum Classification { NOW_SHOWING, COMING_SOON }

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
