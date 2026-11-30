package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cms.cinema.web.CinemaRequestException;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "CMS_CINEMA_PROBE_DB_URL", matches = ".+")
class ShowtimeUpdateTransactionMySqlTest {
    @Test
    void preservesImmutableTargetAndRevalidatesUnderLocks() throws Exception {
        String url = System.getenv("CMS_CINEMA_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_cinema_migration",
                System.getenv("CMS_CINEMA_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_cinema_app", System.getenv("CMS_CINEMA_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        jdbc.update("""
                INSERT INTO movies(id,title,duration_minutes,release_date,created_at,updated_at)
                VALUES(40,'Update Film',90,'2020-01-01',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO screening_rooms(id,name,row_count,column_count,has_showtime_history,created_at,updated_at)
                VALUES (40,'Update Source',1,1,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                       (41,'Update Destination',1,1,FALSE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO physical_seats(room_id,`row_number`,column_number,seat_code)
                VALUES (40,1,1,'A1'),(41,1,1,'A1')
                """);
        var start = LocalDateTime.of(2080, 1, 1, 0, 0);
        seed(jdbc, 40, 40, start);
        seed(jdbc, 41, 40, start.plusHours(2));
        seed(jdbc, 42, 40, start.plusHours(4));
        var service = service(jdbc);
        var noOp = service.admit(UUID.randomUUID(), 40, new ShowtimeUpdateTransaction.Target(40, 40, start, 100),
                deadline());
        assertEquals(7, noOp.target());
        var stamp = stamp(jdbc, 40);
        assertThrows(CinemaRequestException.class, () -> service.commit(noOp, deadline()));
        service.recordBookingBlock(noOp, deadline());
        service.commit(noOp, deadline());
        assertEquals(stamp, stamp(jdbc, 40));

        var target = new ShowtimeUpdateTransaction.Target(40, 41, start.plusHours(2), 110);
        var operation = service.admit(UUID.randomUUID(), 41, target, deadline());
        assertEquals(8, operation.target());
        String context = context(jdbc, operation.id());
        var restarted = service(new JdbcTemplate(source));
        assertEquals(operation, restarted.admit(operation.id(), 41, target, deadline()));
        assertEquals(context, context(jdbc, operation.id()));
        restarted.recordBookingBlock(operation, deadline());
        restarted.commit(operation, deadline());
        assertEquals("41:8:110:MUTATION_IN_PROGRESS", jdbc.queryForObject("""
                SELECT CONCAT(room_id,':',schedule_version,':',ticket_price,':',guard_state) FROM showtimes WHERE id=41
                """, String.class));
        assertEquals(Boolean.TRUE, jdbc.queryForObject(
                "SELECT has_showtime_history FROM screening_rooms WHERE id=41", Boolean.class));
        String committed = stamp(jdbc, 41);
        String committedContext = context(jdbc, operation.id());
        var json = JsonMapper.builder().build();
        assertEquals(json.readTree(context).path("businessContext"), json.readTree(committedContext).path("businessContext"));
        assertEquals("Update Film", json.readTree(committedContext).path("synchronization")
                .path("scheduleSnapshot").path("movieTitle").asString());
        restarted.commit(operation, deadline());
        assertEquals(committed, stamp(jdbc, 41));
        assertEquals(committedContext, context(jdbc, operation.id()));

        var conflictTarget = new ShowtimeUpdateTransaction.Target(40, 41, start.plusHours(4), 110);
        var conflict = service.admit(UUID.randomUUID(), 42, conflictTarget, deadline());
        service.recordBookingBlock(conflict, deadline());
        seed(jdbc, 43, 41, start.plusHours(4));
        assertEquals("CS_SHOWTIME_SCHEDULE_CONFLICT", assertThrows(CinemaRequestException.class,
                () -> service.commit(conflict, deadline())).getMessage());
        assertEquals("40:7:MUTATION_IN_PROGRESS", jdbc.queryForObject("""
                SELECT CONCAT(room_id,':',schedule_version,':',guard_state) FROM showtimes WHERE id=42
                """, String.class));

        for (int i = 0; i < 4; i++) {
            long showtime = 44 + i;
            var time = start.plusHours(6 + 2L * i);
            seed(jdbc, showtime, 40, time);
            var race = service.admit(UUID.randomUUID(), showtime,
                    new ShowtimeUpdateTransaction.Target(40, 40, time, 110), deadline());
            service.recordBookingBlock(race, deadline());
            var ready = new CountDownLatch(2);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var commit = pool.submit(contender(ready, () -> service.commit(race, deadline())));
                var abort = pool.submit(contender(ready, () -> restarted.requestAbort(race, null, deadline())));
                boolean committedFirst = commit.get(5, TimeUnit.SECONDS);
                assertEquals(!committedFirst, abort.get(5, TimeUnit.SECONDS));
                var work = service.current(race.id(), deadline());
                assertEquals(committedFirst ? "LOCAL_COMMITTED" : "BLOCK_ESTABLISHED", work.state());
                assertEquals(committedFirst, work.abortIntent().isNull());
                assertEquals(committedFirst ? 8L : 7L, jdbc.queryForObject(
                        "SELECT schedule_version FROM showtimes WHERE id=?", Long.class, showtime));
            }
        }
    }

    private static Callable<Boolean> contender(CountDownLatch ready, Runnable action) {
        return () -> {
            ready.countDown();
            if (!ready.await(2, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent transaction did not start");
            }
            try {
                action.run();
                return true;
            } catch (CinemaRequestException conflict) {
                assertEquals("CS_COORDINATION_GUARD_BUSY", conflict.getMessage());
                return false;
            }
        };
    }

    private static void seed(JdbcTemplate jdbc, long showtime, long room, LocalDateTime start) {
        jdbc.update("""
                INSERT INTO showtimes(id,movie_id,room_id,start_time,end_time,ticket_price,schedule_version,created_at,updated_at)
                VALUES(?,40,?,?,?,100,7,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """, showtime, room, start, start.plusMinutes(90));
    }

    private static String stamp(JdbcTemplate jdbc, long showtime) {
        return jdbc.queryForObject("SELECT CONCAT(schedule_version,':',updated_at) FROM showtimes WHERE id=?",
                String.class, showtime);
    }

    private static String context(JdbcTemplate jdbc, UUID id) {
        return jdbc.queryForObject("SELECT operation_context FROM coordination_operations WHERE id=?",
                String.class, id.toString());
    }

    private static ShowtimeUpdateTransaction service(JdbcTemplate jdbc) {
        return new ShowtimeUpdateTransaction(jdbc, JsonMapper.builder().build(), new CreateDatabaseDeadline(jdbc));
    }

    private static long deadline() {
        return System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
    }
}
