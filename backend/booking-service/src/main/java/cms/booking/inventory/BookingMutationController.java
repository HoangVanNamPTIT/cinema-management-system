package cms.booking.inventory;

import cms.booking.security.BookingHttpProblems;
import cms.booking.security.BookingInternalSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/internal/v1/showtimes/{showtimeId}")
class BookingMutationController {
    private final BookingMutationBlock mutation;
    private final BookingHttpProblems problems;

    BookingMutationController(BookingMutationBlock mutation, BookingHttpProblems problems) {
        this.mutation = mutation;
        this.problems = problems;
    }

    @PostMapping(path = "/mutation-blocks", consumes = "application/json")
    ResponseEntity<?> block(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        var id = command(showtime, body, 4);
        return outcome(request, id, mutation.establish(id, deadline(request)));
    }

    @PostMapping(path = "/schedule-sync", consumes = "application/json")
    ResponseEntity<?> sync(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        var id = command(showtime, body, 6);
        var schedule = body.path("scheduleSnapshot");
        var layout = body.path("roomLayout");
        if (!schedule.isObject() || schedule.size() != 7 || !layout.isObject() || layout.size() != 3
                || !layout.path("physicalSeats").isArray() || layout.path("physicalSeats").size() > 500) {
            throw new Invalid();
        }
        var seats = new ArrayList<InventoryInitialization.Seat>();
        for (var seat : layout.path("physicalSeats")) {
            if (!seat.isObject() || seat.size() != 4) {
                throw new Invalid();
            }
            seats.add(new InventoryInitialization.Seat(positive(seat.path("physicalSeatId")),
                    integer(seat.path("rowNumber")), integer(seat.path("columnNumber")), text(seat.path("seatCode"))));
        }
        BookingMutationBlock.Synchronization result;
        try {
            var payload = new BookingMutationBlock.Sync(positive(schedule.path("movieId")),
                    text(schedule.path("movieTitle")), positive(schedule.path("roomId")), text(schedule.path("roomName")),
                    time(schedule.path("startTime")), time(schedule.path("endTime")), positive(schedule.path("ticketPrice")),
                    integer(layout.path("rowCount")), integer(layout.path("columnCount")), seats);
            result = mutation.synchronizeFromCommittedCinema(id, payload, deadline(request));
        } catch (IllegalArgumentException | java.time.DateTimeException malformed) {
            throw new Invalid();
        }
        return ok(request, Map.of("operationId", id.id(), "operationState", result.state(),
                "scheduleVersion", id.target(), "inventoryInitialized", result.initialized(), "synchronized", true));
    }

    @PostMapping(path = "/mutation-completion", consumes = "application/json")
    ResponseEntity<?> complete(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        var id = command(showtime, body, 4);
        return outcome(request, id, mutation.completeFromCommittedCinema(id, deadline(request)));
    }

    private ResponseEntity<?> outcome(HttpServletRequest request, BookingMutationBlock.Command id,
            BookingMutationBlock.Outcome outcome) {
        return ok(request, new BookingCoordinationStatus.Status(id.id().toString(), id.base(), id.fence(), id.showtime(),
                "UPDATE_SHOWTIME", outcome.state(), null, outcome.result()));
    }

    private ResponseEntity<?> ok(HttpServletRequest request, Object value) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(value);
    }

    private static BookingMutationBlock.Command command(long showtime, JsonNode body, int size) {
        if (!body.isObject() || body.size() != size) {
            throw new Invalid();
        }
        try {
            String raw = text(body.path("operationId"));
            UUID id = UUID.fromString(raw);
            if (!id.toString().equals(raw)) {
                throw new Invalid();
            }
            return new BookingMutationBlock.Command(id, showtime, positive(body.path("scheduleVersion")),
                    positive(body.path("fencingToken")), positive(body.path("targetScheduleVersion")));
        } catch (IllegalArgumentException malformed) {
            throw new Invalid();
        }
    }

    private static long deadline(HttpServletRequest request) {
        return (Long) request.getAttribute(BookingInternalSecurity.DEADLINE);
    }

    private static long positive(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 1) {
            throw new Invalid();
        }
        return value.asLong();
    }

    private static int integer(JsonNode value) {
        if (!value.canConvertToInt()) {
            throw new Invalid();
        }
        return (int) positive(value);
    }

    private static String text(JsonNode value) {
        if (!value.isString()) {
            throw new Invalid();
        }
        return value.asString();
    }

    private static LocalDateTime time(JsonNode value) {
        String raw = text(value);
        if (!raw.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,6})?Z")) {
            throw new Invalid();
        }
        return LocalDateTime.parse(raw.substring(0, raw.length() - 1));
    }

    @ExceptionHandler(Invalid.class)
    void invalid(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_VALIDATION_FAILED");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    void malformed(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupported(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    @ExceptionHandler(BookingCreateCutoff.Conflict.class)
    void conflict(BookingCreateCutoff.Conflict failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, "BK_COORDINATION_OPERATION_NOT_FOUND".equals(failure.getMessage()) ? 404 : 409,
                failure.getMessage());
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    void unavailable(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    private static final class Invalid extends RuntimeException {}
}
