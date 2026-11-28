package cms.cinema.showtime;

import cms.cinema.web.CinemaInput;
import cms.cinema.web.CinemaRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
class AdminShowtimeQuery {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String FILTERS = """
            FROM showtimes s JOIN movies m ON m.id = s.movie_id
            JOIN screening_rooms r ON r.id = s.room_id
            LEFT JOIN coordination_operations o ON o.id = s.active_operation_id AND o.showtime_id = s.id
              AND o.fencing_token = s.fencing_token
            WHERE (:movieId IS NULL OR s.movie_id = :movieId)
              AND (:roomId IS NULL OR s.room_id = :roomId)
              AND (:status IS NULL OR s.status = :status)
              AND (:dayStart IS NULL OR (s.start_time >= :dayStart AND s.start_time < :dayEnd))
            """;
    private final NamedParameterJdbcTemplate jdbc;

    AdminShowtimeQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Page list(Long movieId, Long roomId, LocalDate day, Status status, int page, int size, Sort sort) {
        if (day != null && day.getYear() < 1000) {
            return new Page(List.of(), page, size, 0, 0);
        }
        var start = day == null ? null : LocalDateTime.ofInstant(day.atStartOfDay(BUSINESS_ZONE).toInstant(), ZoneOffset.UTC);
        var args = new MapSqlParameterSource()
                .addValue("movieId", movieId).addValue("roomId", roomId)
                .addValue("status", status == null ? null : status.name())
                .addValue("dayStart", start).addValue("dayEnd", start == null ? null : start.plusDays(1))
                .addValue("limit", size).addValue("offset", (long) page * size);
        long count = jdbc.queryForObject("SELECT COUNT(*) " + FILTERS, args, Long.class);
        var rows = jdbc.query("""
                SELECT s.id, s.movie_id, s.room_id, s.start_time, s.end_time, s.ticket_price,
                       m.title, r.name AS room_name, s.status, s.schedule_version, s.guard_state,
                       o.operation_type, s.published_at, s.cancelled_at, s.created_at, s.updated_at
                """ + FILTERS + " ORDER BY " + sort.sql + " LIMIT :limit OFFSET :offset", args, AdminShowtimeQuery::row);
        return new Page(rows, page, size, count, Math.toIntExact(Math.ceilDiv(count, size)));
    }

    private static Item row(ResultSet row, int index) throws SQLException {
        String guard = row.getString("guard_state");
        String operation = row.getString("operation_type");
        String coordination = switch (guard) {
            case "IDLE" -> "NONE";
            case "BOOKING_IN_PROGRESS" -> "BOOKING_IN_PROGRESS";
            case "MUTATION_IN_PROGRESS" -> {
                if ("UPDATE_SHOWTIME".equals(operation)) {
                    yield "UPDATE_IN_PROGRESS";
                }
                if ("CANCEL_SHOWTIME".equals(operation)) {
                    yield "CANCEL_IN_PROGRESS";
                }
                throw new CinemaRequestException(500, "SYS_INTERNAL_ERROR");
            }
            default -> throw new CinemaRequestException(500, "SYS_INTERNAL_ERROR");
        };
        return new Item(row.getLong("id"), row.getLong("movie_id"), row.getLong("room_id"),
                instant(row, "start_time"), row.getLong("ticket_price"), row.getString("title"),
                row.getString("room_name"), instant(row, "end_time"), row.getString("status"),
                row.getLong("schedule_version"), coordination, instant(row, "published_at"),
                instant(row, "cancelled_at"), instant(row, "created_at"), instant(row, "updated_at"));
    }

    private static Instant instant(ResultSet row, String name) throws SQLException {
        var value = row.getObject(name, LocalDateTime.class);
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    enum Status { DRAFT, PUBLISHED, CANCELLED }

    enum Sort {
        START_ASC("s.start_time ASC, s.id ASC"),
        START_DESC("s.start_time DESC, s.id ASC"),
        ID_ASC("s.id ASC"),
        ID_DESC("s.id DESC");

        private final String sql;

        Sort(String sql) {
            this.sql = sql;
        }

        static Sort parse(String sort) {
            return switch (sort) {
                case "startTime,asc" -> START_ASC;
                case "startTime,desc" -> START_DESC;
                case "id,asc" -> ID_ASC;
                case "id,desc" -> ID_DESC;
                default -> throw CinemaInput.invalid();
            };
        }
    }

    record Item(long id, long movieId, long roomId, Instant startTime, long ticketPrice, String movieTitle,
                String roomName, Instant endTime, String status, long scheduleVersion, String coordinationStatus,
                Instant publishedAt, Instant cancelledAt, Instant createdAt, Instant updatedAt) {}
    record Page(List<Item> content, int page, int size, long totalElements, int totalPages) {}
}
