package cms.cinema.showtime;

import cms.cinema.web.CinemaRequestException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
class CreateBookingAdmission {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    CreateBookingAdmission(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    Admission admit(UUID operation, long showtime, long version, long user, List<Long> requestedSeats) {
        if (showtime < 1 || version < 1 || user < 1 || requestedSeats.isEmpty() || requestedSeats.size() > 6
                || requestedSeats.stream().anyMatch(seat -> seat == null || seat < 1)
                || requestedSeats.stream().distinct().count() != requestedSeats.size()) {
            throw new CinemaRequestException(400, "SYS_VALIDATION_FAILED");
        }
        var seats = requestedSeats.stream().sorted().toList();
        var prior = lookup(operation);
        if (prior != null) {
            requireContext(prior, showtime, version, user, seats);
            if (prior.terminalResult() != null) {
                return prior;
            }
        }
        var located = jdbc.queryForList("SELECT movie_id FROM showtimes WHERE id=?", Long.class, showtime);
        if (located.isEmpty()) {
            throw new CinemaRequestException(404, "CS_SHOWTIME_NOT_FOUND");
        }
        long movie = located.getFirst();
        var film = jdbc.queryForObject("SELECT title,is_visible FROM movies WHERE id=? FOR UPDATE",
                (row, index) -> new Film(row.getString(1), row.getBoolean(2)), movie);
        var schedule = jdbc.queryForObject("""
                SELECT movie_id,room_id,start_time,end_time,ticket_price,status,schedule_version,
                       guard_state,fencing_token,active_operation_id
                FROM showtimes WHERE id=? FOR UPDATE
                """, (row, index) -> new Schedule(row.getLong(1), row.getLong(2),
                row.getObject(3, LocalDateTime.class), row.getObject(4, LocalDateTime.class), row.getLong(5),
                row.getString(6), row.getLong(7), row.getString(8), row.getLong(9), row.getString(10)), showtime);
        prior = lookup(operation);
        if (prior != null) {
            requireContext(prior, showtime, version, user, seats);
            if ("IN_PROGRESS".equals(prior.state())
                    && (!"BOOKING_IN_PROGRESS".equals(schedule.guard()) || prior.fence() != schedule.fence()
                        || !operation.toString().equals(schedule.active()))) {
                throw inconsistent();
            }
            return prior;
        }
        if (schedule.movie() != movie || !"IDLE".equals(schedule.guard())) {
            throw new CinemaRequestException(409, "CS_COORDINATION_GUARD_BUSY");
        }
        if (schedule.version() != version) {
            throw new CinemaRequestException(409, "CS_SCHEDULE_VERSION_MISMATCH");
        }
        if (!"PUBLISHED".equals(schedule.status())) {
            throw new CinemaRequestException(409, "CS_SHOWTIME_INVALID_STATE");
        }
        if (!film.visible()) {
            throw new CinemaRequestException(409, "CS_SHOWTIME_MOVIE_HIDDEN");
        }
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        if (!schedule.start().isAfter(now)) {
            throw new CinemaRequestException(409, "CS_SHOWTIME_ALREADY_STARTED");
        }
        String room = jdbc.queryForObject("SELECT name FROM screening_rooms WHERE id=?", String.class, schedule.room());
        var snapshot = Map.of("movieId", movie, "movieTitle", film.title(), "roomId", schedule.room(), "roomName", room,
                "startTime", schedule.start().toInstant(ZoneOffset.UTC).toString(),
                "endTime", schedule.end().toInstant(ZoneOffset.UTC).toString(), "ticketPrice", schedule.price());
        var metadata = json.createObjectNode().putNull("abortIntent");
        String context = json.writeValueAsString(Map.of("businessContext",
                Map.of("userId", user, "showtimeSeatIds", seats, "scheduleSnapshot", snapshot), "controlMetadata", metadata));
        long fence = Math.addExact(schedule.fence(), 1);
        jdbc.update("""
                INSERT INTO coordination_operations
                   (id,showtime_id,operation_type,owner_service,schedule_version,fencing_token,operation_state,
                    operation_context,next_recovery_at,created_at,updated_at)
                VALUES (?,?,'CREATE_BOOKING','BOOKING',?,?,'IN_PROGRESS',?,?,?,?)
                """, operation.toString(), showtime, version, fence, context, now.plusSeconds(5), now, now);
        if (jdbc.update("""
                UPDATE showtimes SET guard_state='BOOKING_IN_PROGRESS',fencing_token=?,active_operation_id=?
                WHERE id=? AND guard_state='IDLE'
                """, fence, operation.toString(), showtime) != 1) {
            throw inconsistent();
        }
        return new Admission(operation, showtime, "CREATE_BOOKING", "BOOKING", version, fence, "IN_PROGRESS", context, null, true);
    }

    private Admission lookup(UUID operation) {
        return jdbc.query("""
                SELECT showtime_id,operation_type,owner_service,schedule_version,fencing_token,operation_state,
                       operation_context,terminal_result
                FROM coordination_operations WHERE id=?
                """, (row, index) -> new Admission(operation, row.getLong(1), row.getString(2), row.getString(3),
                row.getLong(4), row.getLong(5), row.getString(6), row.getString(7), row.getString(8), false),
                operation.toString()).stream().findFirst().orElse(null);
    }

    private void requireContext(Admission prior, long showtime, long version, long user, List<Long> seats) {
        if (!"CREATE_BOOKING".equals(prior.type()) || !"BOOKING".equals(prior.owner())) {
            throw new CinemaRequestException(409, "CS_COORDINATION_CONTEXT_MISMATCH");
        }
        var business = json.readTree(prior.context()).path("businessContext");
        var storedOwner = business.path("userId");
        if (!storedOwner.isIntegralNumber() || !storedOwner.canConvertToLong() || storedOwner.asLong() < 1) {
            throw inconsistent();
        }
        if (storedOwner.asLong() != user) {
            throw new CinemaRequestException(404, "CS_SHOWTIME_NOT_FOUND");
        }
        if (prior.showtime() != showtime || prior.version() != version
                || !sameSeats(business.path("showtimeSeatIds"), seats)) {
            throw new CinemaRequestException(409, "CS_COORDINATION_CONTEXT_MISMATCH");
        }
    }

    private static CinemaRequestException inconsistent() {
        return new CinemaRequestException(500, "CS_SHOWTIME_INCONSISTENT");
    }

    private static boolean sameSeats(tools.jackson.databind.JsonNode stored, List<Long> seats) {
        return stored.isArray() && stored.size() == seats.size() && IntStream.range(0, seats.size())
                .allMatch(index -> stored.get(index).isIntegralNumber() && stored.get(index).canConvertToLong()
                        && stored.get(index).asLong() == seats.get(index));
    }

    record Admission(UUID id, long showtime, String type, String owner, long version, long fence, String state,
                     String context, String terminalResult, boolean created) {}
    private record Film(String title, boolean visible) {}
    private record Schedule(long movie, long room, LocalDateTime start, LocalDateTime end, long price, String status,
                            long version, String guard, long fence, String active) {}
}
