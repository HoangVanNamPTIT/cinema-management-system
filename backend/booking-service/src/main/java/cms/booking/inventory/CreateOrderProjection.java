package cms.booking.inventory;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class CreateOrderProjection {
    private final JdbcTemplate jdbc;

    CreateOrderProjection(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Order> current(long owner, long orderId, UUID operation) {
        return jdbc.query("""
                SELECT o.id,o.showtime_id,o.status,o.movie_title,o.room_name,o.showtime_start,o.showtime_end,
                       o.seat_count,o.total_amount,o.unit_price,o.created_at,o.expires_at,
                       i.showtime_seat_id,i.seat_code
                FROM booking_orders o LEFT JOIN booking_items i ON i.order_id=o.id AND i.showtime_id=o.showtime_id
                WHERE o.id=? AND o.user_id=? AND o.creation_operation_id=?
                ORDER BY i.`row_number`,i.column_number
                """, (ResultSet row) -> {
                    if (!row.next()) {
                        return Optional.empty();
                    }
                    var seats = new ArrayList<Seat>();
                    var order = new Order(row.getLong("id"), row.getLong("showtime_id"), row.getString("status"),
                            row.getString("movie_title"), row.getString("room_name"), instant(row, "showtime_start"),
                            row.getInt("seat_count"), row.getLong("total_amount"), instant(row, "created_at"),
                            instant(row, "expires_at"), instant(row, "showtime_end"), seats, row.getLong("unit_price"));
                    do {
                        long id = row.getLong("showtime_seat_id");
                        if (!row.wasNull()) {
                            seats.add(new Seat(id, row.getString("seat_code")));
                        }
                    } while (row.next());
                    if (seats.size() != order.seatCount()) {
                        throw new IllegalStateException("CREATE order has inconsistent items");
                    }
                    return Optional.of(order);
                }, orderId, owner, operation.toString());
    }

    private static Instant instant(ResultSet row, String name) throws SQLException {
        return row.getObject(name, LocalDateTime.class).toInstant(ZoneOffset.UTC);
    }

    record Seat(long showtimeSeatId, String seatCode) {}
    record Order(long id, long showtimeId, String status, String movieTitle, String roomName, Instant showtimeStart,
                 int seatCount, long totalAmount, Instant createdAt, Instant expiresAt, Instant showtimeEnd,
                 List<Seat> seats, long unitPrice) {}
}
