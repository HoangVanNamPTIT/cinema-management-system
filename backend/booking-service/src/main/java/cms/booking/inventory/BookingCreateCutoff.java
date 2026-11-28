package cms.booking.inventory;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class BookingCreateCutoff {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    BookingCreateCutoff(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    // Called only with immutable, authenticated Cinema admission evidence. A null result leaves
    // the operation undecided; the caller must not interpret it as accepted or rejected.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    Terminal rejectIfPastCutoff(Admission command) {
        String context = context(command);
        var control = lock(command.showtimeId());
        var previous = jdbc.query("""
                SELECT showtime_id,operation_type,schedule_version,fencing_token,operation_state,operation_context,terminal_result
                FROM booking_coordination_operations WHERE operation_id=? FOR UPDATE
                """, (row, index) -> new Ledger(row.getLong(1), row.getString(2), row.getLong(3),
                row.getLong(4), row.getString(5), json.readTree(row.getString(6)), row.getString(7)),
                command.operationId().toString());
        if (!previous.isEmpty()) {
            var stored = previous.getFirst();
            if (stored.showtimeId() != command.showtimeId() || !"CREATE_BOOKING".equals(stored.type())
                    || stored.version() != command.version() || stored.fence() != command.fence()
                    || !stored.context().equals(json.readTree(context))) {
                throw new Conflict("CREATE context differs from stored operation");
            }
            if (stored.result() != null) {
                return new Terminal(stored.state(), json.readTree(stored.result()));
            }
            throw new Conflict("Existing operation requires reconciliation");
        }

        boolean controlAbsent = control == null;
        if (controlAbsent) {
            if (beforeCutoff(clock(), command.start())) {
                return null;
            }
            jdbc.update("""
                    INSERT INTO showtime_booking_controls (showtime_id,schedule_version,created_at,updated_at)
                    VALUES (?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, command.showtimeId(), command.version());
            control = lock(command.showtimeId());
        }
        if (!"OPEN".equals(control.state()) || control.version() != command.version()
                || command.fence() <= control.watermark()
                || (control.start() != null && !control.start().equals(command.start()))) {
            throw new Conflict("CREATE fence or schedule is ineligible");
        }

        // Separate DB-clock statement after acquiring the control lock and validating admission.
        LocalDateTime decisionTime = clock();
        if (beforeCutoff(decisionTime, command.start())) {
            if (controlAbsent) {
                throw new Conflict("Database clock moved before cutoff during control creation");
            }
            return null;
        }
        String result = json.writeValueAsString(Map.of("resultType", "REJECTED",
                "errorCode", "BK_SHOWTIME_NOT_ELIGIBLE"));
        jdbc.update("""
                INSERT INTO booking_coordination_operations
                    (operation_id,showtime_id,operation_type,schedule_version,fencing_token,operation_state,
                     operation_context,terminal_result,created_at,updated_at,completed_at)
                VALUES (?,?,'CREATE_BOOKING',?,?,'REJECTED',?,?,?,?,?)
                """, command.operationId().toString(), command.showtimeId(), command.version(), command.fence(),
                context, result, decisionTime, decisionTime, decisionTime);
        jdbc.update("""
                UPDATE showtime_booking_controls SET highest_fencing_token=?,updated_at=? WHERE showtime_id=?
                """, command.fence(), decisionTime, command.showtimeId());
        return new Terminal("REJECTED", json.readTree(result));
    }

    private String context(Admission command) {
        return json.writeValueAsString(Map.of("businessContext", Map.of("userId",command.userId(),
                "showtimeSeatIds",command.seats(),"scheduleSnapshot",Map.of("movieId",command.movieId(),
                        "movieTitle",command.movieTitle(),"roomId",command.roomId(),"roomName",command.roomName(),
                        "startTime",command.start().toInstant(ZoneOffset.UTC).toString(),
                        "endTime",command.end().toInstant(ZoneOffset.UTC).toString(),"ticketPrice",command.price()))));
    }

    static boolean beforeCutoff(LocalDateTime decisionTime, LocalDateTime start) {
        return decisionTime.isBefore(start.minusSeconds(300));
    }

    private LocalDateTime clock() {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private Control lock(long showtimeId) {
        return jdbc.query("""
                SELECT schedule_version,highest_fencing_token,control_state,start_time
                FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, (row, index) -> new Control(row.getLong(1),row.getLong(2),row.getString(3),
                row.getObject(4,LocalDateTime.class)),showtimeId).stream().findFirst().orElse(null);
    }

    record Admission(UUID operationId, long showtimeId, long version, long fence, long userId,
                     List<Long> seats, long movieId, String movieTitle, long roomId, String roomName,
                     LocalDateTime start, LocalDateTime end, long price) {
        Admission {
            if (operationId == null || showtimeId < 1 || version < 1 || fence < 1 || userId < 1
                    || movieId < 1 || roomId < 1 || price < 1 || price > 10_000_000
                    || movieTitle == null || movieTitle.isBlank() || movieTitle.codePointCount(0, movieTitle.length()) > 255
                    || roomName == null || roomName.isBlank() || roomName.codePointCount(0, roomName.length()) > 100
                    || start == null || end == null || !end.isAfter(start) || start.getNano() % 1000 != 0
                    || end.getNano() % 1000 != 0 || seats == null || seats.isEmpty() || seats.size() > 6
                    || seats.stream().anyMatch(seat -> seat == null || seat < 1)
                    || seats.stream().distinct().count() != seats.size()) {
                throw new IllegalArgumentException("Invalid immutable Cinema CREATE context");
            }
            seats = seats.stream().sorted().toList();
        }
    }
    record Terminal(String state, JsonNode result) {}
    private record Control(long version, long watermark, String state, LocalDateTime start) {}
    private record Ledger(long showtimeId, String type, long version, long fence, String state, JsonNode context,
                          String result) {}
    static final class Conflict extends RuntimeException {
        Conflict(String message) {
            super(message);
        }
    }
}
