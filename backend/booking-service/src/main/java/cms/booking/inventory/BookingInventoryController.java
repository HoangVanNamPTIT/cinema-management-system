package cms.booking.inventory;

import cms.booking.payment.PaymentTransport;
import cms.booking.security.BookingHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
class BookingInventoryController {
    private final InventoryInitialization inventory;
    private final PaymentTransport transport;
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final BookingHttpProblems problems;
    private final String origin;
    private final CinemaCircuit cinema;
    private final CreateDatabaseDeadline database;

    BookingInventoryController(InventoryInitialization inventory, PaymentTransport transport, JdbcTemplate jdbc,
            JsonMapper json, BookingHttpProblems problems, CinemaCircuit cinema, CreateDatabaseDeadline database,
            @Value("${CMS_BOOKING_CINEMA_URL:}") String origin) {
        this.inventory = inventory;
        this.transport = transport;
        this.jdbc = jdbc;
        this.json = json;
        this.problems = problems;
        this.origin = origin;
        this.cinema = cinema;
        this.database = database;
    }

    @GetMapping("/api/v1/showtimes/{showtimeId}/seats")
    ResponseEntity<Layout> layout(@PathVariable("showtimeId") long id, HttpServletRequest request) {
        return layout(id, problems.correlationId(request), System.nanoTime() + TimeUnit.SECONDS.toNanos(4));
    }

    ResponseEntity<Layout> layout(long id, String correlation, long deadline) {
        if (id < 1) {
            throw new Problem(400, "SYS_VALIDATION_FAILED");
        }
        if (origin.isBlank()) {
            throw unavailable();
        }
        Context context;
        try {
            context = cinema.call(() -> parse(
                    transport.cinemaContext(URI.create(origin), id, UUID.fromString(correlation), deadline), id));
        } catch (CallNotPermittedException open) {
            throw unavailable();
        }
        if (context == null) {
            throw new Problem(404, "BK_SHOWTIME_NOT_FOUND");
        }
        var snapshot = context.snapshot();
        try {
            if (context.eligible()) {
                try {
                    database.execute(deadline, () -> {
                        inventory.initialize(snapshot);
                        return null;
                    });
                } catch (DuplicateKeyException race) {
                    // Verify the winner in a fresh transaction without repeating the write.
                }
            }
            var layout = database.execute(deadline, () -> read(context));
            return ResponseEntity.ok().header("X-Correlation-ID", correlation).body(layout);
        } catch (PessimisticLockingFailureException | QueryTimeoutException
                | TransactionTimedOutException | CannotCreateTransactionException timeout) {
            throw unavailable();
        }
    }

    private Context parse(PaymentTransport.Reply reply, long id) {
        if (reply.failure() == PaymentTransport.Failure.BUDGET_EXHAUSTED) {
            throw new Problem(503, "SYS_DEPENDENCY_UNAVAILABLE", true);
        }
        if (reply.status() == 401 || reply.status() == 403) {
            JsonNode body;
            try {
                body = json.readTree(reply.body());
            } catch (RuntimeException malformed) {
                throw unavailable();
            }
            String expected = reply.status() == 401 ? "SYS_AUTHENTICATION_REQUIRED" : "SYS_ACCESS_DENIED";
            if (body.path("status").asInt() == reply.status() && expected.equals(body.path("code").asString())) {
                throw new Problem(503, "SYS_DEPENDENCY_UNAVAILABLE", true);
            }
            throw unavailable();
        }
        if (reply.failure() != null || (reply.status() != 200 && reply.status() != 404)) {
            throw unavailable();
        }
        try {
            var body = json.readTree(reply.body());
            if (reply.status() == 404) {
                if (body.path("status").asInt() == 404 && "CS_SHOWTIME_NOT_FOUND".equals(body.path("code").asString())) {
                    return null;
                }
                throw unavailable();
            }
            String status = body.path("status").asString();
            var eligible = body.path("bookingEligible");
            var visible = body.path("movieVisible");
            if (positive(body, "showtimeId") != id || !List.of("DRAFT", "PUBLISHED", "CANCELLED").contains(status)
                    || !eligible.isBoolean() || !visible.isBoolean() || !body.path("physicalSeats").isArray()
                    || (eligible.asBoolean() && (!"PUBLISHED".equals(status) || !visible.asBoolean()))) {
                throw unavailable();
            }
            var start = utc(body, "startTime");
            var end = utc(body, "endTime");
            long price = positive(body, "ticketPrice");
            positive(body, "movieId");
            if (price > 10_000_000 || !end.isAfter(start)
                    || !validName(body.path("movieTitle"), 255) || !validName(body.path("roomName"), 100)) {
                throw unavailable();
            }
            var seats = new ArrayList<InventoryInitialization.Seat>();
            for (var seat : body.path("physicalSeats")) {
                seats.add(new InventoryInitialization.Seat(positive(seat, "physicalSeatId"),
                        Math.toIntExact(positive(seat, "rowNumber")), Math.toIntExact(positive(seat, "columnNumber")),
                        seat.path("seatCode").asString()));
            }
            var snapshot = new InventoryInitialization.Snapshot(id, positive(body, "scheduleVersion"),
                    positive(body, "roomId"), start, end, Math.toIntExact(positive(body, "rowCount")),
                    Math.toIntExact(positive(body, "columnCount")), seats);
            InventoryInitialization.validate(snapshot);
            return new Context(snapshot, price, eligible.asBoolean() && Instant.now().isBefore(start.toInstant(ZoneOffset.UTC)));
        } catch (Problem rejected) {
            throw rejected;
        } catch (RuntimeException malformed) {
            throw unavailable();
        }
    }

    private Layout read(Context context) {
        var expected = context.snapshot();
        return jdbc.query("""
                SELECT c.*,s.id AS seat_id,s.physical_seat_id,s.seat_code,s.`row_number`,s.column_number,s.status
                FROM showtime_booking_controls c LEFT JOIN showtime_seats s ON s.showtime_id=c.showtime_id
                WHERE c.showtime_id=? ORDER BY s.`row_number`,s.column_number
                """, row -> {
                    if (!row.next()) {
                        throw new Problem(409, "BK_SHOWTIME_NOT_ELIGIBLE");
                    }
                    if (row.getLong("schedule_version") != expected.version()) {
                        throw new Problem(409, "BK_INVENTORY_VERSION_MISMATCH");
                    }
                    if (!row.getBoolean("inventory_initialized")) {
                        throw new Problem(409, "BK_SHOWTIME_NOT_ELIGIBLE");
                    }
                    var seats = new ArrayList<Seat>();
                    if (row.getLong("room_id") != expected.roomId()
                            || !expected.start().equals(row.getObject("start_time", LocalDateTime.class))
                            || !expected.end().equals(row.getObject("end_time", LocalDateTime.class))) {
                        throw inconsistent();
                    }
                    boolean eligible = context.eligible() && "OPEN".equals(row.getString("control_state"));
                    do {
                        int index = seats.size();
                        long physical = row.getLong("physical_seat_id");
                        int r = row.getInt("row_number");
                        int c = row.getInt("column_number");
                        String code = row.getString("seat_code");
                        if (index >= expected.seats().size() || !expected.seats().get(index)
                                .equals(new InventoryInitialization.Seat(physical, r, c, code))) {
                            throw inconsistent();
                        }
                        seats.add(new Seat(row.getLong("seat_id"), physical, code, r, c, row.getString("status")));
                    } while (row.next());
                    if (seats.size() != expected.seats().size()) {
                        throw inconsistent();
                    }
                    return new Layout(expected.showtimeId(), expected.version(), expected.roomId(), context.price(),
                            expected.rows(), expected.columns(), eligible, seats);
                }, expected.showtimeId());
    }

    private static long positive(JsonNode body, String field) {
        var node = body.path(field);
        if (!node.isIntegralNumber() || !node.canConvertToLong() || node.asLong() < 1) {
            throw unavailable();
        }
        return node.asLong();
    }

    private static boolean validName(JsonNode value, int max) {
        if (!value.isString()) {
            return false;
        }
        String name = value.asString();
        return !name.isBlank() && name.codePointCount(0, name.length()) <= max;
    }

    private static LocalDateTime utc(JsonNode body, String field) {
        String text = body.path(field).asString();
        if (!text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](\\.[0-9]{1,6})?Z")) {
            throw unavailable();
        }
        return LocalDateTime.ofInstant(Instant.parse(text), ZoneOffset.UTC);
    }

    private static Problem unavailable() {
        return new Problem(503, "SYS_DEPENDENCY_UNAVAILABLE");
    }

    private static Problem inconsistent() {
        return new Problem(500, "BK_INVENTORY_INCONSISTENT");
    }

    @ExceptionHandler(Problem.class)
    void rejected(Problem failure, HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, failure.status, failure.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    void malformed(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(DataAccessException.class)
    void database(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
    }

    record Context(InventoryInitialization.Snapshot snapshot, long price, boolean eligible) {}
    record Seat(long id, long physicalSeatId, String seatCode, int rowNumber, int columnNumber, String status) {}
    record Layout(long showtimeId, long scheduleVersion, long roomId, long ticketPrice, int rowCount,
                  int columnCount, boolean bookingEligible, List<Seat> seats) {}

    static final class Problem extends RuntimeException {
        private final int status;
        private final boolean ignoredByBreaker;

        boolean ignoredByBreaker() {
            return ignoredByBreaker;
        }

        Problem(int status, String code) {
            this(status, code, false);
        }

        Problem(int status, String code, boolean ignoredByBreaker) {
            super(code);
            this.status = status;
            this.ignoredByBreaker = ignoredByBreaker;
        }
    }
}
