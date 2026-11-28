package cms.booking.inventory;

import cms.booking.security.BookingHttpProblems;
import cms.booking.security.BookingInternalSecurity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.JsonNode;

@RestController
class BookingCreateExecution {
    private final BookingCreateCutoff booking;
    private final BookingHttpProblems problems;

    BookingCreateExecution(BookingCreateCutoff booking, BookingHttpProblems problems) {
        this.booking = booking;
        this.problems = problems;
    }

    @PostMapping(path = "/internal/v1/showtimes/{showtimeId}/booking-operations", consumes = "application/json")
    ResponseEntity<BookingCoordinationStatus.Status> execute(@PathVariable("showtimeId") long showtime,
            @RequestBody JsonNode payload, HttpServletRequest request) {
        var command = parse(showtime, payload);
        if (!(request.getAttribute(BookingInternalSecurity.DEADLINE) instanceof Long deadline)
                || deadline - System.nanoTime() <= 0) {
            throw new Rejected(503, "SYS_DEPENDENCY_UNAVAILABLE");
        }
        var terminal = booking.allocate(command);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(
                new BookingCoordinationStatus.Status(command.operationId().toString(), command.version(),
                        command.fence(), showtime, "CREATE_BOOKING", terminal.state(), null, terminal.result()));
    }

    private static BookingCreateCutoff.Admission parse(long showtime, JsonNode body) {
        try {
            var snapshot = body.path("scheduleSnapshot");
            var ids = body.path("showtimeSeatIds");
            if (!body.isObject() || body.size() != 6 || !snapshot.isObject() || snapshot.size() != 7
                    || !ids.isArray() || ids.isEmpty() || ids.size() > 6) {
                throw invalid();
            }
            String operation = text(body, "operationId");
            UUID id = UUID.fromString(operation);
            if (!id.toString().equals(operation)) {
                throw invalid();
            }
            var seats = new ArrayList<Long>();
            ids.forEach(seat -> seats.add(number(seat)));
            return new BookingCreateCutoff.Admission(id, showtime, number(body.path("scheduleVersion")),
                    number(body.path("fencingToken")), number(body.path("userId")), seats,
                    number(snapshot.path("movieId")), text(snapshot, "movieTitle"), number(snapshot.path("roomId")),
                    text(snapshot, "roomName"), stamp(snapshot, "startTime"), stamp(snapshot, "endTime"),
                    number(snapshot.path("ticketPrice")));
        } catch (IllegalArgumentException | java.time.DateTimeException malformed) {
            throw invalid();
        }
    }

    private static long number(JsonNode value) {
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.asLong() < 1) {
            throw invalid();
        }
        return value.asLong();
    }

    private static String text(JsonNode node, String field) {
        var value = node.path(field);
        if (!value.isString()) {
            throw invalid();
        }
        return value.asString();
    }

    private static LocalDateTime stamp(JsonNode node, String field) {
        String value = text(node, field);
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](\\.[0-9]{1,6})?Z")
                || value.compareTo("1000") < 0) {
            throw invalid();
        }
        return LocalDateTime.ofInstant(Instant.parse(value), ZoneOffset.UTC);
    }

    private static Rejected invalid() {
        return new Rejected(400, "SYS_VALIDATION_FAILED");
    }

    @ExceptionHandler(Rejected.class)
    void rejected(Rejected failure, HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, failure.status, failure.getMessage());
    }

    @ExceptionHandler(BookingCreateCutoff.Conflict.class)
    void conflict(BookingCreateCutoff.Conflict failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, 409, failure.getMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    void malformed(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupported(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    void database(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    private static final class Rejected extends RuntimeException {
        private final int status;

        Rejected(int status, String code) {
            super(code);
            this.status = status;
        }
    }
}
