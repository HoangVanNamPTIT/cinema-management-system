package cms.booking.inventory;

import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class BookingMutationBlock {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final CreateDatabaseDeadline database;

    BookingMutationBlock(JdbcTemplate jdbc, JsonMapper json, CreateDatabaseDeadline database) {
        this.jdbc = jdbc;
        this.json = json;
        this.database = database;
    }

    Outcome establish(Command command, long deadline) {
        try {
            return database.execute(deadline, () -> establishLocked(command));
        } catch (DuplicateKeyException race) {
            return database.execute(deadline, () -> {
                var existing = existing(command, lock(command.showtime()));
                if (existing == null) {
                    throw conflict("BK_COORDINATION_BLOCK_CONFLICT");
                }
                return existing.outcome();
            });
        }
    }

    private Outcome establishLocked(Command command) {
        var control = lock(command.showtime());
        var existing = existing(command, control);
        if (existing != null) {
            return existing.outcome();
        }
        if (control == null) {
            jdbc.update("""
                    INSERT INTO showtime_booking_controls(showtime_id,schedule_version,created_at,updated_at)
                    VALUES (?,?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                    """, command.showtime(), command.base());
            control = lock(command.showtime());
        }
        if (command.fence() < control.fence()) {
            throw conflict("BK_STALE_FENCING_TOKEN");
        }
        if (command.fence() == control.fence() || !"OPEN".equals(control.state())) {
            throw conflict("BK_COORDINATION_BLOCK_CONFLICT");
        }
        if (control.version() != command.base()) {
            throw conflict("BK_COORDINATION_CONTEXT_MISMATCH");
        }
        boolean history = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM booking_orders WHERE showtime_id=?)
                """, Boolean.class, command.showtime()));
        var now = clock();
        String state = history ? "REJECTED" : "BLOCK_ESTABLISHED";
        var result = history ? json.createObjectNode().put("resultType", "REJECTED")
                .put("errorCode", "BK_SHOWTIME_HAS_BOOKING_HISTORY") : null;
        if (history) {
            jdbc.update("""
                    UPDATE showtime_booking_controls SET highest_fencing_token=?,updated_at=? WHERE showtime_id=?
                    """, command.fence(), now, command.showtime());
        } else {
            jdbc.update("""
                    UPDATE showtime_booking_controls SET control_state='MUTATION_BLOCKED',highest_fencing_token=?,
                        active_operation_id=?,updated_at=? WHERE showtime_id=?
                    """, command.fence(), command.id().toString(), now, command.showtime());
        }
        jdbc.update("""
                INSERT INTO booking_coordination_operations(operation_id,showtime_id,operation_type,schedule_version,
                    fencing_token,operation_state,operation_context,terminal_result,created_at,updated_at,completed_at)
                VALUES (?,?,'UPDATE_SHOWTIME',?,?,?,?,?,?,?,?)
                """, command.id().toString(), command.showtime(), command.base(), command.fence(), state,
                json.createObjectNode().put("targetScheduleVersion", command.target()).toString(),
                result == null ? null : result.toString(), now, now, history ? now : null);
        return new Outcome(state, result);
    }

    // The C02 caller must supply the identity of a validated, durably committed Cinema update.
    Outcome completeFromCommittedCinema(Command command, long deadline) {
        return database.execute(deadline, () -> {
            var control = lock(command.showtime());
            var prior = existing(command, control);
            if (prior == null) {
                throw conflict("BK_COORDINATION_OPERATION_NOT_FOUND");
            }
            if ("COMPLETED".equals(prior.outcome().state())) {
                return prior.outcome();
            }
            if (!"BLOCK_ESTABLISHED".equals(prior.outcome().state())) {
                throw conflict("BK_COORDINATION_INVALID_STATE");
            }
            var stored = prior.context();
            boolean hasSync = stored.path("scheduleSnapshot").isObject() && stored.path("roomLayout").isObject();
            boolean noOp = command.target() == command.base();
            if (control.version() != command.target()
                    || (noOp ? stored.size() != 1 : !hasSync)) {
                throw conflict("BK_COORDINATION_INVALID_STATE");
            }
            var now = clock();
            var result = json.createObjectNode().put("resultType", "SHOWTIME_UPDATED")
                    .put("targetScheduleVersion", command.target());
            jdbc.update("""
                    UPDATE showtime_booking_controls SET control_state='OPEN',active_operation_id=NULL,updated_at=?
                    WHERE showtime_id=?
                    """, now, command.showtime());
            jdbc.update("""
                    UPDATE booking_coordination_operations SET operation_state='COMPLETED',terminal_result=?,
                        completed_at=?,updated_at=? WHERE operation_id=?
                    """, result.toString(), now, now, command.id().toString());
            return new Outcome("COMPLETED", result);
        });
    }

    private Stored existing(Command command, Control control) {
        return jdbc.query("""
                SELECT showtime_id,operation_type,schedule_version,fencing_token,operation_state,
                    operation_context,terminal_result
                FROM booking_coordination_operations WHERE operation_id=? FOR UPDATE
                """, (row, index) -> {
                    var context = json.readTree(row.getString(6));
                    var target = context.path("targetScheduleVersion");
                    if (row.getLong(1) != command.showtime() || !"UPDATE_SHOWTIME".equals(row.getString(2))
                            || row.getLong(3) != command.base() || row.getLong(4) != command.fence()
                            || !target.isIntegralNumber() || !target.canConvertToLong()
                            || target.asLong() != command.target()) {
                        throw conflict("BK_COORDINATION_CONTEXT_MISMATCH");
                    }
                    String state = row.getString(5);
                    if ("BLOCK_ESTABLISHED".equals(state) && (control == null
                            || control.fence() != command.fence() || !"MUTATION_BLOCKED".equals(control.state())
                            || !command.id().toString().equals(control.active())
                            || (control.version() != command.base() && control.version() != command.target()))) {
                        throw conflict("BK_COORDINATION_BLOCK_CONFLICT");
                    }
                    String result = row.getString(7);
                    return new Stored(context, new Outcome(state, result == null ? null : json.readTree(result)));
                }, command.id().toString()).stream().findFirst().orElse(null);
    }

    private Control lock(long showtime) {
        return jdbc.query("""
                SELECT schedule_version,highest_fencing_token,control_state,active_operation_id
                FROM showtime_booking_controls WHERE showtime_id=? FOR UPDATE
                """, (row, index) -> new Control(row.getLong(1), row.getLong(2), row.getString(3),
                row.getString(4)), showtime).stream().findFirst().orElse(null);
    }

    private LocalDateTime clock() {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private static BookingCreateCutoff.Conflict conflict(String code) {
        return new BookingCreateCutoff.Conflict(code);
    }

    record Command(UUID id, long showtime, long base, long fence, long target) {
        Command {
            if (id == null || showtime < 1 || base < 1 || fence < 1 || target < base || target - base > 1) {
                throw new IllegalArgumentException("Invalid mutation identity");
            }
        }
    }

    record Outcome(String state, JsonNode result) {}
    private record Control(long version, long fence, String state, String active) {}
    private record Stored(JsonNode context, Outcome outcome) {}
}
