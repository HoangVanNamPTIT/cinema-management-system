package cms.cinema.showtime;

import cms.cinema.web.CinemaRequestException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.LongStream;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
class ShowtimeUpdateTransaction {
    static final java.util.Map<String, Integer> ABORT_CAUSES = java.util.Map.of(
            "CS_SHOWTIME_SCHEDULE_CONFLICT", 409, "CS_SHOWTIME_ALREADY_STARTED", 409,
            "CS_SHOWTIME_INVALID_STATE", 409, "CS_SHOWTIME_INVALID_MOVIE_REFERENCE", 422,
            "CS_SHOWTIME_INVALID_ROOM_REFERENCE", 422, "CS_SHOWTIME_START_TIME_INVALID", 422,
            "CS_SHOWTIME_BEFORE_RELEASE_DATE", 422);
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final CreateDatabaseDeadline database;

    ShowtimeUpdateTransaction(JdbcTemplate jdbc, JsonMapper json, CreateDatabaseDeadline database) {
        this.jdbc = jdbc;
        this.json = json;
        this.database = database;
    }

    Admission admit(UUID id, long showtime, Target requested, long deadline) {
        return admit(id, showtime, requested, deadline, false);
    }

    Admission admitPublic(UUID id, long showtime, Target requested, long deadline) {
        return admit(id, showtime, requested, deadline, true);
    }

    private Admission admit(UUID id, long showtime, Target requested, long deadline, boolean join) {
        if (id == null || showtime < 1) {
            throw new IllegalArgumentException("Invalid update identity");
        }
        return database.execute(deadline, () -> {
            var schedule = lock(showtime, requested);
            var prior = stored(id);
            if (prior != null) {
                var accepted = prior.admission();
                if (accepted.showtime() != showtime || !accepted.requested().equals(requested)) {
                    throw problem(409, "CS_COORDINATION_CONTEXT_MISMATCH");
                }
                if (!owns(schedule, accepted, "LOCAL_COMMITTED".equals(prior.state()) ? accepted.target() : accepted.base())) {
                    throw problem(409, "CS_COORDINATION_GUARD_BUSY");
                }
                return accepted;
            }
            if (join && "MUTATION_IN_PROGRESS".equals(schedule.guard()) && schedule.active() != null) {
                // The showtime lock serializes concurrent admissions and protects the active pointer.
                UUID active = UUID.fromString(schedule.active());
                var work = activeUpdate(active);
                if (work != null && work.admission().requested().equals(requested)
                        && owns(schedule, work.admission(), "LOCAL_COMMITTED".equals(work.state())
                                ? work.admission().target() : work.admission().base())) {
                    return work.admission();
                }
            }
            if (!"IDLE".equals(schedule.guard())) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            var end = validate(showtime, schedule, requested);
            long target = same(schedule, requested, end) ? schedule.version() : Math.addExact(schedule.version(), 1);
            var admission = new Admission(id, showtime, schedule.version(), Math.addExact(schedule.fence(), 1),
                    target, requested, end);
            var context = json.createObjectNode();
            var business = context.putObject("businessContext").put("targetScheduleVersion", target);
            business.putObject("targetSnapshot").put("movieId", requested.movie()).put("roomId", requested.room())
                    .put("startTime", utc(requested.start())).put("endTime", utc(end)).put("ticketPrice", requested.price());
            context.putObject("controlMetadata").putNull("abortIntent");
            var now = clock();
            jdbc.update("""
                    INSERT INTO coordination_operations(id,showtime_id,operation_type,owner_service,schedule_version,
                        fencing_token,operation_state,operation_context,next_recovery_at,created_at,updated_at)
                    VALUES (?,?,'UPDATE_SHOWTIME','CINEMA',?,?,'IN_PROGRESS',?,?,?,?)
                    """, id.toString(), showtime, admission.base(), admission.fence(), context.toString(),
                    now.plusSeconds(5), now, now);
            jdbc.update("""
                    UPDATE showtimes SET guard_state='MUTATION_IN_PROGRESS',active_operation_id=?,fencing_token=? WHERE id=?
                    """, id.toString(), admission.fence(), showtime);
            return admission;
        });
    }

    // Call only after validating matching durable BK08 evidence that Booking owns the no-history block.
    void recordBookingBlock(Admission admission, long deadline) {
        database.execute(deadline, () -> {
            var schedule = lock(admission.showtime(), admission.requested());
            var prior = matched(admission);
            if (!owns(schedule, admission, admission.base())) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            if ("IN_PROGRESS".equals(prior.state())) {
                jdbc.update("""
                        UPDATE coordination_operations SET operation_state='BLOCK_ESTABLISHED',updated_at=UTC_TIMESTAMP(6)
                        WHERE id=?
                        """, admission.id().toString());
            } else if (!"BLOCK_ESTABLISHED".equals(prior.state())) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            return null;
        });
    }

    void commit(Admission admission, long deadline) {
        database.execute(deadline, () -> {
            var schedule = lock(admission.showtime(), admission.requested());
            var prior = matched(admission);
            if ("LOCAL_COMMITTED".equals(prior.state()) && owns(schedule, admission, admission.target())) {
                return null;
            }
            if (!"BLOCK_ESTABLISHED".equals(prior.state()) || !owns(schedule, admission, admission.base())
                    || !prior.abortIntent().isNull()) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            var target = admission.requested();
            var end = validate(admission.showtime(), schedule, target);
            boolean noOp = admission.target() == admission.base();
            if (!end.equals(admission.end()) || noOp != same(schedule, target, end)) {
                throw new TargetChanged();
            }
            var now = clock();
            var context = (tools.jackson.databind.node.ObjectNode) prior.context().deepCopy();
            if (!noOp) {
                if (context.has("synchronization")) {
                    throw problem(409, "CS_COORDINATION_CONTEXT_MISMATCH");
                }
                writeSynchronization(context.putObject("synchronization"), admission);
                jdbc.update("""
                        UPDATE showtimes SET movie_id=?,room_id=?,start_time=?,end_time=?,ticket_price=?,
                            schedule_version=?,updated_at=? WHERE id=?
                        """, target.movie(), target.room(), target.start(), end, target.price(),
                        admission.target(), now, admission.showtime());
                jdbc.update("""
                        UPDATE screening_rooms SET has_showtime_history=TRUE,updated_at=?
                        WHERE id=? AND NOT has_showtime_history
                        """, now, target.room());
            }
            jdbc.update("""
                    UPDATE coordination_operations SET operation_state='LOCAL_COMMITTED',operation_context=?,updated_at=? WHERE id=?
                    """, context.toString(), now, admission.id().toString());
            return null;
        });
    }

    Work current(UUID id, long deadline) {
        return database.execute(deadline, () -> {
            var prior = stored(id, false);
            if (prior == null) {
                return null;
            }
            var admission = prior.admission();
            boolean committed = "LOCAL_COMMITTED".equals(prior.state());
            if (!committed && !"BLOCK_ESTABLISHED".equals(prior.state()) && !"IN_PROGRESS".equals(prior.state())) {
                return null;
            }
            boolean matched = Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS(SELECT 1 FROM showtimes WHERE id=? AND active_operation_id=?
                        AND guard_state='MUTATION_IN_PROGRESS' AND schedule_version=? AND fencing_token=?)
                    """, Boolean.class, admission.showtime(), id.toString(),
                    committed ? admission.target() : admission.base(), admission.fence()));
            return matched ? new Work(admission, prior.state(), prior.context().path("synchronization"),
                    prior.abortIntent()) : null;
        });
    }

    void requestAbort(Admission admission, String cause, long deadline) {
        database.execute(deadline, () -> {
            if (!lockOwnedBase(admission)) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            var prior = matched(admission);
            if (!"BLOCK_ESTABLISHED".equals(prior.state())) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            if (prior.abortIntent().isNull()) {
                var intent = json.createObjectNode().put("requestedAt", utc(clock())).put("causeErrorCode", cause);
                jdbc.update("""
                        UPDATE coordination_operations SET operation_context=JSON_SET(operation_context,
                            '$.controlMetadata.abortIntent',CAST(? AS JSON)),updated_at=UTC_TIMESTAMP(6) WHERE id=?
                        """, intent.toString(), admission.id().toString());
            }
            return null;
        });
    }

    void finishAbort(Admission admission, JsonNode result, long deadline) {
        database.execute(deadline, () -> {
            if (!lockOwnedBase(admission)) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            var prior = matched(admission);
            if (!"BLOCK_ESTABLISHED".equals(prior.state()) || !prior.abortIntent().isObject()) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            jdbc.update("""
                    UPDATE coordination_operations SET operation_state='ABORTED',terminal_result=?,
                        completed_at=UTC_TIMESTAMP(6),updated_at=UTC_TIMESTAMP(6),next_recovery_at=NULL WHERE id=?
                    """, result.toString(), admission.id().toString());
            jdbc.update("UPDATE showtimes SET guard_state='IDLE',active_operation_id=NULL WHERE id=?", admission.showtime());
            return null;
        });
    }

    private boolean lockOwnedBase(Admission admission) {
        return !jdbc.queryForList("""
                SELECT id FROM showtimes WHERE id=? AND active_operation_id=? AND schedule_version=?
                    AND fencing_token=? AND guard_state='MUTATION_IN_PROGRESS' FOR UPDATE
                """, Long.class, admission.showtime(), admission.id().toString(),
                admission.base(), admission.fence()).isEmpty();
    }

    void finish(Admission admission, boolean rejected, JsonNode result, long deadline) {
        database.execute(deadline, () -> {
            var schedule = lock(admission.showtime(), admission.requested());
            var prior = matched(admission);
            if (!(rejected ? "IN_PROGRESS" : "LOCAL_COMMITTED").equals(prior.state())
                    || !owns(schedule, admission, rejected ? admission.base() : admission.target())
                    || !prior.abortIntent().isNull()) {
                throw problem(409, "CS_COORDINATION_GUARD_BUSY");
            }
            var now = clock();
            jdbc.update("""
                    UPDATE coordination_operations SET operation_state=?,terminal_result=?,completed_at=?,
                        updated_at=?,next_recovery_at=NULL WHERE id=?
                    """, rejected ? "REJECTED" : "COMPLETED", result.toString(), now, now, admission.id().toString());
            jdbc.update("UPDATE showtimes SET guard_state='IDLE',active_operation_id=NULL WHERE id=?", admission.showtime());
            return null;
        });
    }

    private void writeSynchronization(tools.jackson.databind.node.ObjectNode payload, Admission admission) {
        var target = admission.requested();
        String title = jdbc.queryForObject("SELECT title FROM movies WHERE id=?", String.class, target.movie());
        var layout = jdbc.queryForObject("SELECT row_count,column_count,name FROM screening_rooms WHERE id=?",
                (row, index) -> new Layout(row.getInt(1), row.getInt(2), row.getString(3)), target.room());
        payload.putObject("scheduleSnapshot").put("movieId", target.movie()).put("movieTitle", title)
                .put("roomId", target.room()).put("roomName", layout.name()).put("startTime", utc(target.start()))
                .put("endTime", utc(admission.end())).put("ticketPrice", target.price());
        var seats = payload.putObject("roomLayout").put("rowCount", layout.rows()).put("columnCount", layout.columns())
                .putArray("physicalSeats");
        jdbc.query("""
                SELECT id,seat_code,`row_number`,column_number FROM physical_seats WHERE room_id=?
                ORDER BY `row_number`,column_number
                """, row -> {
                    seats.addObject().put("physicalSeatId", row.getLong(1)).put("seatCode", row.getString(2))
                            .put("rowNumber", row.getInt(3)).put("columnNumber", row.getInt(4));
                }, target.room());
    }

    private LocalDateTime validate(long showtime, Schedule schedule, Target target) {
        if (!"DRAFT".equals(schedule.status()) && !"PUBLISHED".equals(schedule.status())) {
            throw problem(409, "CS_SHOWTIME_INVALID_STATE");
        }
        var movie = jdbc.queryForObject("SELECT duration_minutes,release_date,is_visible FROM movies WHERE id=?",
                (row, index) -> new Movie(row.getInt(1), row.getObject(2, LocalDate.class), row.getBoolean(3)), target.movie());
        if (!movie.visible()) {
            throw problem(422, "CS_SHOWTIME_INVALID_MOVIE_REFERENCE");
        }
        if (!Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT has_showtime_history FROM screening_rooms WHERE id=?", Boolean.class, schedule.keys().room()))) {
            throw problem(500, "CS_SHOWTIME_INCONSISTENT");
        }
        var room = jdbc.queryForObject("SELECT row_count,column_count FROM screening_rooms WHERE id=?",
                (row, index) -> new Room(row.getInt(1), row.getInt(2)), target.room());
        if (!ShowtimePublication.layoutMatches(jdbc, target.room(), room.rows(), room.columns())) {
            throw problem(500, "CS_SHOWTIME_INCONSISTENT");
        }
        var end = target.start().plusMinutes(movie.duration());
        if (end.getYear() > 9999) {
            throw problem(422, "CS_SHOWTIME_START_TIME_INVALID");
        }
        if (target.start().atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"))
                .toLocalDate().isBefore(movie.release())) {
            throw problem(422, "CS_SHOWTIME_BEFORE_RELEASE_DATE");
        }
        boolean overlap = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM showtimes WHERE room_id=? AND id<>?
                    AND status IN ('DRAFT','PUBLISHED') AND start_time<? AND end_time>?)
                """, Boolean.class, target.room(), showtime, end, target.start()));
        var now = clock();
        if (!now.isBefore(schedule.start())) {
            throw problem(409, "CS_SHOWTIME_ALREADY_STARTED");
        }
        if (!now.isBefore(target.start())) {
            throw problem(422, "CS_SHOWTIME_START_TIME_INVALID");
        }
        if (overlap) {
            throw problem(409, "CS_SHOWTIME_SCHEDULE_CONFLICT");
        }
        return end;
    }

    private Schedule lock(long showtime, Target target) {
        var keys = jdbc.query("SELECT movie_id,room_id FROM showtimes WHERE id=?",
                (row, index) -> new Keys(row.getLong(1), row.getLong(2)), showtime);
        if (keys.isEmpty()) {
            throw problem(404, "CS_SHOWTIME_NOT_FOUND");
        }
        var key = keys.getFirst();
        LongStream.of(key.movie(), target.movie()).distinct().sorted().forEach(movie -> {
            if (jdbc.queryForList("SELECT id FROM movies WHERE id=? FOR UPDATE", Long.class, movie).isEmpty()) {
                throw problem(422, "CS_SHOWTIME_INVALID_MOVIE_REFERENCE");
            }
        });
        LongStream.of(key.room(), target.room()).distinct().sorted().forEach(room -> {
            if (jdbc.queryForList("SELECT id FROM screening_rooms WHERE id=? FOR UPDATE", Long.class, room).isEmpty()) {
                throw problem(422, "CS_SHOWTIME_INVALID_ROOM_REFERENCE");
            }
        });
        var schedule = jdbc.queryForObject("""
                SELECT movie_id,room_id,start_time,end_time,ticket_price,schedule_version,fencing_token,
                    guard_state,active_operation_id,status FROM showtimes WHERE id=? FOR UPDATE
                """, (row, index) -> new Schedule(new Keys(row.getLong(1), row.getLong(2)),
                row.getObject(3, LocalDateTime.class), row.getObject(4, LocalDateTime.class), row.getLong(5),
                row.getLong(6), row.getLong(7), row.getString(8), row.getString(9), row.getString(10)), showtime);
        if (!key.equals(schedule.keys())) {
            throw problem(409, "CS_COORDINATION_GUARD_BUSY");
        }
        return schedule;
    }

    private Stored matched(Admission admission) {
        var stored = stored(admission.id());
        if (stored == null || !stored.admission().equals(admission)) {
            throw problem(409, "CS_COORDINATION_CONTEXT_MISMATCH");
        }
        return stored;
    }

    private Stored activeUpdate(UUID id) {
        boolean update = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM coordination_operations WHERE id=? AND owner_service='CINEMA'
                    AND operation_type='UPDATE_SHOWTIME' AND operation_state IN
                        ('IN_PROGRESS','BLOCK_ESTABLISHED','LOCAL_COMMITTED'))
                """, Boolean.class, id.toString()));
        return update ? stored(id) : null;
    }

    private Stored stored(UUID id) {
        return stored(id, true);
    }

    private Stored stored(UUID id, boolean lock) {
        return jdbc.query("""
                SELECT showtime_id,operation_type,owner_service,schedule_version,fencing_token,operation_state,
                    operation_context FROM coordination_operations WHERE id=?
                """ + (lock ? " FOR UPDATE" : ""), (row, index) -> {
                    if (!"UPDATE_SHOWTIME".equals(row.getString(2)) || !"CINEMA".equals(row.getString(3))) {
                        throw problem(409, "CS_COORDINATION_CONTEXT_MISMATCH");
                    }
                    var context = json.readTree(row.getString(7));
                    var business = context.path("businessContext");
                    var target = business.path("targetSnapshot");
                    var request = new Target(target.path("movieId").asLong(), target.path("roomId").asLong(),
                            parsed(target.path("startTime")), target.path("ticketPrice").asLong());
                    return new Stored(new Admission(id, row.getLong(1), row.getLong(4), row.getLong(5),
                            business.path("targetScheduleVersion").asLong(), request, parsed(target.path("endTime"))),
                            row.getString(6), context.path("controlMetadata").path("abortIntent"), context);
                }, id.toString()).stream().findFirst().orElse(null);
    }

    private LocalDateTime clock() {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private static boolean owns(Schedule schedule, Admission admission, long version) {
        return schedule.version() == version && schedule.fence() == admission.fence()
                && "MUTATION_IN_PROGRESS".equals(schedule.guard()) && admission.id().toString().equals(schedule.active());
    }

    private static boolean same(Schedule schedule, Target target, LocalDateTime end) {
        return schedule.keys().equals(new Keys(target.movie(), target.room())) && schedule.start().equals(target.start())
                && schedule.end().equals(end) && schedule.price() == target.price();
    }

    private static String utc(LocalDateTime time) {
        return time.toInstant(ZoneOffset.UTC).toString();
    }

    private static LocalDateTime parsed(JsonNode value) {
        return LocalDateTime.ofInstant(Instant.parse(value.asString()), ZoneOffset.UTC);
    }

    private static CinemaRequestException problem(int status, String code) {
        return new CinemaRequestException(status, code);
    }

    record Target(long movie, long room, LocalDateTime start, long price) {
        Target {
            if (movie < 1 || room < 1 || start == null || start.getYear() < 1000 || start.getYear() > 9999
                    || start.getNano() % 1000 != 0 || price < 1 || price > 10_000_000) {
                throw new IllegalArgumentException("Invalid update target");
            }
        }
    }
    record Admission(UUID id, long showtime, long base, long fence, long target, Target requested, LocalDateTime end) {}
    record Work(Admission admission, String state, JsonNode synchronization, JsonNode abortIntent) {}
    static final class TargetChanged extends RuntimeException {}
    private record Stored(Admission admission, String state, JsonNode abortIntent, JsonNode context) {}
    private record Layout(int rows, int columns, String name) {}
    private record Keys(long movie, long room) {}
    private record Movie(int duration, LocalDate release, boolean visible) {}
    private record Room(int rows, int columns) {}
    private record Schedule(Keys keys, LocalDateTime start, LocalDateTime end, long price, long version, long fence,
                            String guard, String active, String status) {}
}
