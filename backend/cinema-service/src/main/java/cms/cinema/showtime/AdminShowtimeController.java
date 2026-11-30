package cms.cinema.showtime;

import cms.cinema.security.CinemaHttpProblems;
import cms.cinema.web.CinemaInput;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.io.IOException;
import cms.cinema.web.CinemaRequestException;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
class AdminShowtimeController {
    private final AdminShowtimeQuery showtimes;
    private final CinemaHttpProblems problems;
    private final ShowtimePublication publication;
    private final ShowtimeDraft drafts;

    AdminShowtimeController(AdminShowtimeQuery showtimes, CinemaHttpProblems problems, ShowtimePublication publication,
            ShowtimeDraft drafts) {
        this.showtimes = showtimes;
        this.problems = problems;
        this.publication = publication;
        this.drafts = drafts;
    }

    @PostMapping(path = "/api/v1/admin/showtimes", consumes = "application/json")
    ResponseEntity<AdminShowtimeQuery.Item> create(@RequestBody JsonNode body, HttpServletRequest request) {
        var input = scheduleInput(body);
        return ResponseEntity.status(201).header("X-Correlation-ID", problems.correlationId(request))
                .body(drafts.create(input.movie(), input.room(), input.start(), input.price()));
    }

    static ScheduleInput scheduleInput(JsonNode body) {
        CinemaInput.requireFieldCount(body, 4);
        long movie = positive(body.path("movieId"));
        long room = positive(body.path("roomId"));
        long price = positive(body.path("ticketPrice"));
        String start = body.path("startTime").asString();
        if (price > 10_000_000 || !start.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](\\.[0-9]{1,6})?Z")) {
            throw CinemaInput.invalid();
        }
        LocalDateTime time;
        try {
            time = LocalDateTime.parse(start.substring(0, start.length() - 1));
        } catch (DateTimeParseException invalid) {
            throw CinemaInput.invalid();
        }
        return new ScheduleInput(movie, room, time, price);
    }

    record ScheduleInput(long movie, long room, LocalDateTime start, long price) {}

    private static long positive(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 1) {
            throw CinemaInput.invalid();
        }
        return value.asLong();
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
