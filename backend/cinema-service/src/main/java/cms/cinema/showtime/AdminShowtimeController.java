package cms.cinema.showtime;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.io.IOException;
import cms.cinema.web.CinemaRequestException;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AdminShowtimeController {
    private final AdminShowtimeQuery showtimes;
    private final CinemaHttpProblems problems;
    private final ShowtimePublication publication;

    AdminShowtimeController(AdminShowtimeQuery showtimes, CinemaHttpProblems problems, ShowtimePublication publication) {
        this.showtimes = showtimes;
        this.problems = problems;
        this.publication = publication;
    }

    @PostMapping("/api/v1/admin/showtimes/{showtimeId}/publish")
    ResponseEntity<AdminShowtimeQuery.Item> publish(@PathVariable("showtimeId") long id, HttpServletRequest request)
            throws IOException {
        CinemaInput.requirePositiveId(id);
        if (request.getInputStream().read() != -1) {
            throw new CinemaRequestException(400, "SYS_INVALID_REQUEST");
        }
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(publication.publish(id));
    }

    @GetMapping("/api/v1/admin/showtimes")
    ResponseEntity<AdminShowtimeQuery.Page> list(
            @RequestParam(name = "movieId", required = false) Long movieId,
            @RequestParam(name = "roomId", required = false) Long roomId,
            @RequestParam(name = "date", required = false) String date,
            @RequestParam(name = "status", required = false) AdminShowtimeQuery.Status status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "startTime,asc") String sort,
            HttpServletRequest request) {
        if (movieId != null) {
            CinemaInput.requirePositiveId(movieId);
        }
        if (roomId != null) {
            CinemaInput.requirePositiveId(roomId);
        }
        if (page < 0 || size < 1 || size > 100) {
            throw CinemaInput.invalid();
        }
        LocalDate day = date == null ? null : CinemaInput.date(date);
        var rows = showtimes.list(movieId, roomId, day, status, page, size, AdminShowtimeQuery.Sort.parse(sort));
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(rows);
    }
}
