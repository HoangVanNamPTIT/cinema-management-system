package cms.booking.inventory;

import cms.booking.security.BookingHttpProblems;
import cms.booking.security.BookingInternalSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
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
class BookingCancellationController {
    private final BookingCancellationBlock cancellation;
    private final BookingHttpProblems problems;

    BookingCancellationController(BookingCancellationBlock cancellation, BookingHttpProblems problems) {
        this.cancellation = cancellation;
        this.problems = problems;
    }

    @PostMapping(path = "/cancellation-blocks", consumes = "application/json")
    ResponseEntity<?> block(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        var identity = identity(showtime, body, 4);
        BookingCancellationBlock.Command command;
        try {
            String start = body.path("startTime").asString();
            if (!start.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,6})?Z")) {
                throw new IllegalArgumentException();
            }
            command = new BookingCancellationBlock.Command(identity.id(), showtime, identity.version(),
                    identity.fence(), LocalDateTime.parse(start.substring(0, start.length() - 1)));
        } catch (IllegalArgumentException | java.time.DateTimeException invalid) {
            throw new Invalid();
        }
        return ok(request, cancellation.establish(command, deadline(request)));
    }

    @PostMapping(path = "/cancellation-processing", consumes = "application/json")
    ResponseEntity<?> process(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        return ok(request, cancellation.process(identity(showtime, body, 3), deadline(request)));
    }

    @PostMapping(path = "/cancellation-completion", consumes = "application/json")
    ResponseEntity<?> complete(@PathVariable("showtimeId") long showtime, @RequestBody JsonNode body,
            HttpServletRequest request) {
        return ok(request, cancellation.complete(identity(showtime, body, 3), deadline(request)));
    }

    private ResponseEntity<?> ok(HttpServletRequest request, Object value) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(value);
    }

    private static long deadline(HttpServletRequest request) {
        return (Long) request.getAttribute(BookingInternalSecurity.DEADLINE);
    }

    private static BookingCancellationBlock.Identity identity(long showtime, JsonNode body, int fields) {
        try {
            if (showtime < 1 || !body.isObject() || body.size() != fields) {
                throw new Invalid();
            }
            String raw = body.path("operationId").asString();
            var id = UUID.fromString(raw);
            if (!id.toString().equals(raw)) {
                throw new Invalid();
            }
            return new BookingCancellationBlock.Identity(id, showtime, positive(body.path("scheduleVersion")),
                    positive(body.path("fencingToken")));
        } catch (IllegalArgumentException malformed) {
            throw new Invalid();
        }
    }

    private static long positive(JsonNode node) {
        if (!node.isIntegralNumber() || !node.canConvertToLong() || node.asLong() < 1) {
            throw new Invalid();
        }
        return node.asLong();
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

    @ExceptionHandler(IllegalStateException.class)
    void inconsistent(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 500, "SYS_INTERNAL_ERROR");
    }

    private static final class Invalid extends RuntimeException {}
}
