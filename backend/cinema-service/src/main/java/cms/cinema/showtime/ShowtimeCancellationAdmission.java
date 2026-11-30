package cms.cinema.showtime;

import cms.cinema.web.CinemaRequestException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
class ShowtimeCancellationAdmission {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final CreateDatabaseDeadline database;

    ShowtimeCancellationAdmission(JdbcTemplate jdbc, JsonMapper json, CreateDatabaseDeadline database) {
        this.jdbc = jdbc;
        this.json = json;
        this.database = database;
    }

    Admission admit(UUID operation, long showtime, long deadline) {
        if (operation == null || showtime < 1) {
            throw new IllegalArgumentException("Invalid cancellation identity");
        }
        return database.execute(deadline, () -> admitLocked(operation, showtime));
    }

    private Admission admitLocked(UUID operation, long showtime) {
        var keys = jdbc.query("SELECT movie_id,room_id FROM showtimes WHERE id=?",
                (row, index) -> new Keys(row.getLong(1), row.getLong(2)), showtime);
        if (keys.isEmpty()) {
            throw new CinemaRequestException(404, "CS_SHOWTIME_NOT_FOUND");
        }
        var key = keys.getFirst();
        jdbc.queryForObject("SELECT id FROM movies WHERE id=? FOR UPDATE", Long.class, key.movie());
        jdbc.queryForObject("SELECT id FROM screening_rooms WHERE id=? FOR UPDATE", Long.class, key.room());
        var schedule = jdbc.queryForObject("""
                SELECT movie_id,room_id,start_time,status,schedule_version,fencing_token,guard_state,active_operation_id
                FROM showtimes WHERE id=? FOR UPDATE
                """, (row, index) -> new Schedule(new Keys(row.getLong(1), row.getLong(2)),
                row.getObject(3, LocalDateTime.class), row.getString(4), row.getLong(5), row.getLong(6),
                row.getString(7), row.getString(8)), showtime);
        if (!key.equals(schedule.keys())) {
            throw conflict("CS_COORDINATION_GUARD_BUSY");
        }
        var existing = jdbc.query("""
                SELECT showtime_id,operation_type,owner_service,schedule_version,fencing_token,operation_state,
                    operation_context FROM coordination_operations WHERE id=? FOR UPDATE
                """, (row, index) -> {
                    if (row.getLong(1) != showtime || !"CANCEL_SHOWTIME".equals(row.getString(2))
                            || !"CINEMA".equals(row.getString(3))) {
                        throw conflict("CS_COORDINATION_CONTEXT_MISMATCH");
                    }
                    if (!"IN_PROGRESS".equals(row.getString(6)) || schedule.version() != row.getLong(4)
                            || schedule.fence() != row.getLong(5) || !"MUTATION_IN_PROGRESS".equals(schedule.guard())
                            || !operation.toString().equals(schedule.active())
                            || !context(schedule.start()).equals(json.readTree(row.getString(7)))) {
                        throw conflict("CS_COORDINATION_GUARD_BUSY");
                    }
                    return new Admission(operation, showtime, row.getLong(4), row.getLong(5), schedule.start());
                }, operation.toString());
        if (!existing.isEmpty()) {
            return existing.getFirst();
        }
        if (!"IDLE".equals(schedule.guard())) {
            throw conflict("CS_COORDINATION_GUARD_BUSY");
        }
        if (!"DRAFT".equals(schedule.status()) && !"PUBLISHED".equals(schedule.status())) {
            throw conflict("CS_SHOWTIME_INVALID_STATE");
        }
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        if (!now.isBefore(schedule.start())) {
            throw conflict("CS_SHOWTIME_ALREADY_STARTED");
        }
        long fence = Math.addExact(schedule.fence(), 1);
        jdbc.update("""
                INSERT INTO coordination_operations(id,showtime_id,operation_type,owner_service,schedule_version,
                    fencing_token,operation_state,operation_context,next_recovery_at,created_at,updated_at)
                VALUES (?,?,'CANCEL_SHOWTIME','CINEMA',?,?,'IN_PROGRESS',?,?,?,?)
                """, operation.toString(), showtime, schedule.version(), fence, context(schedule.start()).toString(),
                now.plusSeconds(5), now, now);
        jdbc.update("""
                UPDATE showtimes SET guard_state='MUTATION_IN_PROGRESS',fencing_token=?,active_operation_id=? WHERE id=?
                """, fence, operation.toString(), showtime);
        return new Admission(operation, showtime, schedule.version(), fence, schedule.start());
    }

    private tools.jackson.databind.JsonNode context(LocalDateTime start) {
        var value = json.createObjectNode();
        value.putObject("businessContext").put("startTime", start.toInstant(ZoneOffset.UTC).toString());
        value.putObject("controlMetadata").putNull("abortIntent");
        return value;
    }

    private static CinemaRequestException conflict(String code) {
        return new CinemaRequestException(409, code);
    }

    record Admission(UUID operation, long showtime, long version, long fence, LocalDateTime start) {}
    private record Keys(long movie, long room) {}
    private record Schedule(Keys keys, LocalDateTime start, String status, long version, long fence, String guard,
                            String active) {}
}
