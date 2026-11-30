package cms.booking.payment;

import cms.booking.security.BookingHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
class PersonalBookingReads {
    private final JdbcTemplate jdbc;
    private final BookingHttpProblems problems;
    private final BookingHoldRelease holds;

    PersonalBookingReads(JdbcTemplate jdbc, BookingHttpProblems problems, BookingHoldRelease holds) {
        this.jdbc = jdbc;
        this.problems = problems;
        this.holds = holds;
    }

    @PostMapping("/api/v1/booking-orders/{orderId}/cancel")
    ResponseEntity<CancelledOrder> cancel(@PathVariable("orderId") long id, @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest request) throws IOException {
        requireId(id);
        if (request.getInputStream().read() != -1) {
            throw rejected(400, "SYS_INVALID_REQUEST");
        }
        holds.cancel(id, owner(jwt));
        var value = detail(id, jwt, request).getBody();
        return response(new CancelledOrder(value.id(), value.showtimeId(), value.status(), value.movieTitle(),
                value.roomName(), value.showtimeStart(), value.seatCount(), value.totalAmount(), value.createdAt(),
                value.expiresAt(), value.showtimeEnd(), value.seats(), value.unitPrice()), request);
    }

    @GetMapping("/api/v1/booking-orders")
    ResponseEntity<Page<Summary>> list(@AuthenticationPrincipal Jwt jwt, HttpServletRequest request,
            @RequestParam(name = "page", required = false) String pageValue,
            @RequestParam(name = "size", required = false) String sizeValue,
            @RequestParam(name = "sort", defaultValue = "createdAt,desc") String sort) {
        return response(readPage(pageValue, sizeValue, sort, owner(jwt), (row, index) -> summary(row)), request);
    }

    @GetMapping("/api/v1/admin/booking-orders")
    ResponseEntity<Page<AdminSummary>> adminList(HttpServletRequest request,
            @RequestParam(name = "page", required = false) String pageValue,
            @RequestParam(name = "size", required = false) String sizeValue,
            @RequestParam(name = "sort", defaultValue = "createdAt,desc") String sort,
            @RequestParam(name = "status", required = false) String status) {
        if (status != null) {
            throw rejected(400, "SYS_VALIDATION_FAILED");
        }
        return response(readPage(pageValue, sizeValue, sort, null, (row, index) -> {
            var order = summary(row);
            return new AdminSummary(order.id(), order.showtimeId(), order.status(), order.movieTitle(),
                    order.roomName(), order.showtimeStart(), order.seatCount(), order.totalAmount(), order.createdAt(),
                    order.expiresAt(), row.getLong("user_id"));
        }), request);
    }

    private <T> Page<T> readPage(String pageValue, String sizeValue, String sort, Long owner, RowMapper<T> mapper) {
        long page = number(pageValue, 0);
        long size = number(sizeValue, 20);
        if (page < 0 || size < 1 || size > 100) {
            throw rejected(400, "SYS_VALIDATION_FAILED");
        }
        String order = switch (sort) {
            case "createdAt,asc" -> "created_at ASC, id ASC";
            case "createdAt,desc" -> "created_at DESC, id DESC";
            default -> throw rejected(400, "SYS_VALIDATION_FAILED");
        };
        // A count row preserves the totals even when the requested page is empty.
        return jdbc.query("""
                WITH matching AS (SELECT * FROM booking_orders WHERE ? IS NULL OR user_id=?),
                selected AS (SELECT * FROM matching ORDER BY %s LIMIT ? OFFSET ?)
                SELECT selected.*, totals.total FROM (SELECT COUNT(*) AS total FROM matching) totals
                LEFT JOIN selected ON TRUE ORDER BY %s
                """.formatted(order, order), (ResultSet result) -> {
                    result.next();
                    long total = result.getLong("total");
                    var items = new ArrayList<T>();
                    do {
                        if (result.getObject("id") != null) {
                            items.add(mapper.mapRow(result, items.size()));
                        }
                    } while (result.next());
                    return new Page<>(items, page, size, total, Math.ceilDiv(total, size));
                }, owner, owner, size, page > Long.MAX_VALUE / size ? Long.MAX_VALUE : page * size);
    }

    @GetMapping("/api/v1/booking-orders/{orderId}")
    ResponseEntity<Detail> detail(@PathVariable("orderId") long id, @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest request) {
        return response(readDetail(id, owner(jwt)).detail(), request);
    }

    @GetMapping("/api/v1/admin/booking-orders/{orderId}")
    ResponseEntity<AdminDetail> adminDetail(@PathVariable("orderId") long id, HttpServletRequest request) {
        var record = readDetail(id, null);
        var value = record.detail();
        if ("CONFIRMED".equals(value.status()) && record.ticket() == null) {
            throw rejected(500, "SYS_INTERNAL_ERROR");
        }
        return response(new AdminDetail(value.id(), value.showtimeId(), value.status(), value.movieTitle(),
                value.roomName(), value.showtimeStart(), value.seatCount(), value.totalAmount(), value.createdAt(),
                value.expiresAt(), value.showtimeEnd(), value.seats(), value.unitPrice(), value.confirmedAt(),
                value.cancelledAt(), value.expiredAt(), value.cancellationReason(), value.latestPaymentAttempt(),
                record.userId(), record.ticket()), request);
    }

    @GetMapping("/api/v1/admin/showtimes/{showtimeId}/confirmed-orders")
    ResponseEntity<List<ConfirmedOrder>> confirmedOrders(@PathVariable("showtimeId") long showtime,
            HttpServletRequest request) {
        requireId(showtime);
        var orders = jdbc.query("""
                SELECT c.control_state,o.id,o.user_id,o.showtime_id,o.total_amount,o.confirmed_at
                FROM showtime_booking_controls c
                LEFT JOIN booking_orders o ON o.showtime_id=c.showtime_id AND o.status='CONFIRMED'
                  AND c.control_state IN ('CANCELLATION_BLOCKED','CANCELLED')
                WHERE c.showtime_id=? ORDER BY o.id
                """, (ResultSet row) -> {
                    if (!row.next()) {
                        throw rejected(404, "BK_SHOWTIME_NOT_FOUND");
                    }
                    String state = row.getString("control_state");
                    if (!"CANCELLATION_BLOCKED".equals(state) && !"CANCELLED".equals(state)) {
                        throw rejected(409, "BK_SHOWTIME_NOT_ELIGIBLE");
                    }
                    var confirmed = new ArrayList<ConfirmedOrder>();
                    do {
                        if (row.getObject("id") != null) {
                            confirmed.add(new ConfirmedOrder(row.getLong("id"), row.getLong("user_id"),
                                    row.getLong("showtime_id"), row.getLong("total_amount"), time(row, "confirmed_at")));
                        }
                    } while (row.next());
                    return confirmed;
                }, showtime);
        return response(orders, request);
    }

    private OrderDetail readDetail(long id, Long owner) {
        requireId(id);
        return jdbc.query("""
                SELECT o.*, i.showtime_seat_id, i.seat_code, a.id AS attempt_id, a.status AS attempt_status,
                       a.payment_transaction_id, a.accepted_at, a.resolved_at,
                       t.ticket_code, t.issued_at, c.control_state
                FROM booking_orders o
                LEFT JOIN booking_items i ON i.order_id=o.id
                LEFT JOIN tickets t ON t.order_id=o.id
                LEFT JOIN showtime_booking_controls c ON c.showtime_id=o.showtime_id
                LEFT JOIN payment_attempts a ON a.id=(
                   SELECT candidate.id FROM payment_attempts candidate WHERE candidate.order_id=o.id
                   ORDER BY (candidate.reserved_order_key IS NOT NULL) DESC, candidate.accepted_at DESC, candidate.id DESC
                   LIMIT 1
                )
                WHERE o.id=? AND (? IS NULL OR o.user_id=?) ORDER BY i.`row_number`, i.column_number
                """, (ResultSet row) -> {
                    if (!row.next()) {
                        throw rejected(404, "BK_ORDER_NOT_FOUND");
                    }
                    var summary = summary(row);
                    long userId = row.getLong("user_id");
                    String ticketCode = row.getString("ticket_code");
                    var issuedAt = time(row, "issued_at");
                    boolean valid = validTicket(summary.status(), row.getString("control_state"));
                    var attempt = row.getString("attempt_id") == null ? null
                            : new Attempt(row.getString("attempt_id"), row.getString("attempt_status"),
                                    row.getString("payment_transaction_id"), time(row, "accepted_at"), time(row, "resolved_at"));
                    var seats = new ArrayList<Seat>();
                    var value = new Detail(summary.id(), summary.showtimeId(), summary.status(), summary.movieTitle(),
                            summary.roomName(), summary.showtimeStart(), summary.seatCount(), summary.totalAmount(),
                            summary.createdAt(), summary.expiresAt(), time(row,"showtime_end"), seats,
                            row.getLong("unit_price"), time(row,"confirmed_at"), time(row,"cancelled_at"),
                            time(row,"expired_at"), row.getString("cancellation_reason"), attempt);
                    do {
                        if (row.getObject("showtime_seat_id") != null) {
                            seats.add(new Seat(row.getLong("showtime_seat_id"), row.getString("seat_code")));
                        }
                    } while (row.next());
                    requireSeats(seats.size(), summary.seatCount());
                    var ticket = ticketCode == null ? null : new Ticket(ticketCode, id, summary.movieTitle(),
                            summary.roomName(), summary.showtimeStart(), seats.stream().map(Seat::seatCode).toList(),
                            summary.totalAmount(), issuedAt, valid);
                    return new OrderDetail(value, userId, ticket);
                }, id, owner, owner);
    }

    @GetMapping("/api/v1/booking-orders/{orderId}/ticket")
    ResponseEntity<Ticket> ticket(@PathVariable("orderId") long id, @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest request) {
        requireId(id);
        var ticket = jdbc.query("""
                SELECT o.*, t.ticket_code, t.issued_at, c.control_state, i.seat_code
                FROM booking_orders o LEFT JOIN tickets t ON t.order_id=o.id
                LEFT JOIN showtime_booking_controls c ON c.showtime_id=o.showtime_id
                LEFT JOIN booking_items i ON i.order_id=o.id
                WHERE o.id=? AND o.user_id=? ORDER BY i.`row_number`, i.column_number
                """, (ResultSet row) -> {
                    if (!row.next()) {
                        throw rejected(404, "BK_ORDER_NOT_FOUND");
                    }
                    boolean confirmed = "CONFIRMED".equals(row.getString("status"));
                    String code = row.getString("ticket_code");
                    if (code == null) {
                        throw confirmed ? rejected(500, "SYS_INTERNAL_ERROR") : rejected(404, "BK_TICKET_NOT_FOUND");
                    }
                    String control = row.getString("control_state");
                    var seats = new ArrayList<String>();
                    var value = new Ticket(code, id, row.getString("movie_title"), row.getString("room_name"),
                            time(row,"showtime_start"), seats, row.getLong("total_amount"), time(row,"issued_at"),
                            validTicket(row.getString("status"), control));
                    int expected = row.getInt("seat_count");
                    do {
                        if (row.getString("seat_code") != null) {
                            seats.add(row.getString("seat_code"));
                        }
                    } while (row.next());
                    requireSeats(seats.size(), expected);
                    return value;
                }, id, owner(jwt));
        return response(ticket, request);
    }

    private static long owner(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }

    private static boolean validTicket(String orderStatus, String control) {
        return "CONFIRMED".equals(orderStatus) && ("OPEN".equals(control) || "MUTATION_BLOCKED".equals(control));
    }

    private static void requireSeats(int actual, int expected) {
        if (actual != expected) {
            throw rejected(500, "SYS_INTERNAL_ERROR");
        }
    }

    private static void requireId(long id) {
        if (id < 1) {
            throw rejected(400, "SYS_VALIDATION_FAILED");
        }
    }

    private static long number(String value, long fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            if (value.matches("-?[0-9]+")) {
                return Long.parseLong(value);
            }
        } catch (NumberFormatException overflow) {
            throw rejected(400, "SYS_INVALID_REQUEST");
        }
        throw rejected(400, "SYS_INVALID_REQUEST");
    }

    private static Summary summary(ResultSet row) throws SQLException {
        return new Summary(row.getLong("id"), row.getLong("showtime_id"), row.getString("status"),
                row.getString("movie_title"), row.getString("room_name"), time(row,"showtime_start"),
                row.getInt("seat_count"), row.getLong("total_amount"), time(row,"created_at"), time(row,"expires_at"));
    }

    private static Instant time(ResultSet row, String column) throws SQLException {
        var value = row.getObject(column, LocalDateTime.class);
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    private <T> ResponseEntity<T> response(T value, HttpServletRequest request) {
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request)).body(value);
    }

    private static BookingPaymentAdmission.Rejected rejected(int status, String code) {
        return new BookingPaymentAdmission.Rejected(status, code);
    }

    @ExceptionHandler(BookingPaymentAdmission.Rejected.class)
    void rejected(BookingPaymentAdmission.Rejected failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, failure.status(), failure.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    void malformed(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    void failed(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if ("POST".equals(request.getMethod())) {
            problems.write(request, response, 503, "SYS_OPERATION_OUTCOME_UNKNOWN");
        } else {
            problems.write(request, response, 500, "SYS_INTERNAL_ERROR");
        }
    }

    record Summary(long id, long showtimeId, String status, String movieTitle, String roomName, Instant showtimeStart,
                   int seatCount, long totalAmount, Instant createdAt, Instant expiresAt) {}
    record AdminSummary(long id, long showtimeId, String status, String movieTitle, String roomName,
                        Instant showtimeStart, int seatCount, long totalAmount, Instant createdAt, Instant expiresAt,
                        long userId) {}
    record ConfirmedOrder(long orderId, long userId, long showtimeId, long totalAmount, Instant confirmedAt) {}
    record Page<T>(List<T> content, long page, long size, long totalElements, long totalPages) {}
    record Seat(long showtimeSeatId, String seatCode) {}
    record Attempt(String id, String status, String paymentTransactionId, Instant acceptedAt, Instant resolvedAt) {}
    record Detail(long id, long showtimeId, String status, String movieTitle, String roomName, Instant showtimeStart,
                  int seatCount, long totalAmount, Instant createdAt, Instant expiresAt, Instant showtimeEnd,
                  List<Seat> seats, long unitPrice, Instant confirmedAt, Instant cancelledAt, Instant expiredAt,
                  String cancellationReason, Attempt latestPaymentAttempt) {}
    record AdminDetail(long id, long showtimeId, String status, String movieTitle, String roomName,
                       Instant showtimeStart, int seatCount, long totalAmount, Instant createdAt, Instant expiresAt,
                       Instant showtimeEnd, List<Seat> seats, long unitPrice, Instant confirmedAt, Instant cancelledAt,
                       Instant expiredAt, String cancellationReason, Attempt latestPaymentAttempt, long userId,
                       Ticket ticket) {}
    private record OrderDetail(Detail detail, long userId, Ticket ticket) {}
    record Ticket(String ticketCode, long orderId, String movieTitle, String roomName, Instant showtimeStart,
                  List<String> seatCodes, long totalAmount, Instant issuedAt, boolean valid) {}
    record CancelledOrder(long id, long showtimeId, String status, String movieTitle, String roomName,
                          Instant showtimeStart, int seatCount, long totalAmount, Instant createdAt, Instant expiresAt,
                          Instant showtimeEnd, List<Seat> seats, long unitPrice) {}
}
