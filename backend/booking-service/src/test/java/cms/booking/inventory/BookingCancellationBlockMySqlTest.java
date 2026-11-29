package cms.booking.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "CMS_BOOKING_PROBE_DB_URL", matches = ".+")
class BookingCancellationBlockMySqlTest {
    @Test
    void duplicateAdmissionAndLateDeliveryConverge() throws Exception {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var service = new BookingCancellationBlock(jdbc, JsonMapper.builder().build(), new CreateDatabaseDeadline(jdbc));
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        var command = new BookingCancellationBlock.Command(UUID.randomUUID(), 100, 7, 2, now.plusHours(1));
        var barrier = new CyclicBarrier(2);
        BookingCoordinationStatus.Status original;
        try (var threads = Executors.newFixedThreadPool(2)) {
            var first = threads.submit(() -> {
                barrier.await(2, TimeUnit.SECONDS);
                return service.establish(command, deadline());
            });
            var second = threads.submit(() -> {
                barrier.await(2, TimeUnit.SECONDS);
                return service.establish(command, deadline());
            });
            original = first.get(6, TimeUnit.SECONDS);
            assertEquals(original, second.get(6, TimeUnit.SECONDS));
        }
        assertEquals("BLOCK_ESTABLISHED", original.operationState());
        assertNotNull(original.blockedAt());
        assertEquals("CANCELLATION_BLOCKED:2:0", jdbc.queryForObject("""
                SELECT CONCAT(control_state,':',highest_fencing_token,':',inventory_initialized)
                FROM showtime_booking_controls WHERE showtime_id=100
                """, String.class));

        var restartedJdbc = new JdbcTemplate(source);
        var restarted = new BookingCancellationBlock(restartedJdbc, JsonMapper.builder().build(),
                new CreateDatabaseDeadline(restartedJdbc));
        assertEquals(original, restarted.establish(command, deadline()));
        var changed = new BookingCancellationBlock.Command(command.id(), 100, 7, 2, now.plusHours(2));
        assertEquals("BK_COORDINATION_CONTEXT_MISMATCH", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> restarted.establish(changed, deadline())).getMessage());
        var stale = new BookingCancellationBlock.Command(UUID.randomUUID(), 100, 7, 1, command.start());
        assertEquals("BK_STALE_FENCING_TOKEN", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> restarted.establish(stale, deadline())).getMessage());
        var late = new BookingCancellationBlock.Command(UUID.randomUUID(), 101, 7, 4, now);
        var rejected = restarted.establish(late, deadline());
        assertEquals("REJECTED", rejected.operationState());
        assertEquals("BK_CANCELLATION_DEADLINE_EXCEEDED", rejected.result().path("errorCode").asString());
        assertEquals(rejected, restarted.establish(late, deadline()));
        assertEquals("OPEN:4:0", jdbc.queryForObject("""
                SELECT CONCAT(control_state,':',highest_fencing_token,':',inventory_initialized)
                FROM showtime_booking_controls WHERE showtime_id=101
                """, String.class));
        assertEquals(2, jdbc.queryForObject("""
                SELECT COUNT(*) FROM booking_coordination_operations WHERE showtime_id IN (100,101)
                """, Integer.class));

        jdbc.update("""
                INSERT INTO showtime_booking_controls(showtime_id,schedule_version,created_at,updated_at)
                VALUES (102,7,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        var observer = new JdbcTemplate(new DriverManagerDataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")));
        try (var threads = Executors.newSingleThreadExecutor(); var lock = source.getConnection()) {
            lock.setAutoCommit(false);
            try (var statement = lock.createStatement()) {
                statement.executeQuery("SELECT showtime_id FROM showtime_booking_controls WHERE showtime_id=102 FOR UPDATE").close();
                var start = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6) + INTERVAL 1200000 MICROSECOND",
                        (row, index) -> row.getObject(1, LocalDateTime.class));
                var delayed = new BookingCancellationBlock.Command(UUID.randomUUID(), 102, 7, 5, start);
                var pending = threads.submit(() -> restarted.establish(delayed, deadline()));
                boolean observedWait = false;
                long observeUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(900);
                while (System.nanoTime() < observeUntil && !observedWait) {
                    observedWait = observer.queryForObject("""
                            SELECT COUNT(*) FROM performance_schema.data_lock_waits w
                            JOIN performance_schema.data_locks l ON l.ENGINE_LOCK_ID=w.REQUESTING_ENGINE_LOCK_ID
                            WHERE l.OBJECT_SCHEMA='booking_db' AND l.OBJECT_NAME='showtime_booking_controls'
                            """, Integer.class) > 0;
                    if (!observedWait) {
                        Thread.sleep(20);
                    }
                }
                assertTrue(observedWait);
                jdbc.queryForObject("SELECT SLEEP(1.25)", Integer.class);
                lock.commit();
                assertEquals("REJECTED", pending.get(6, TimeUnit.SECONDS).operationState());
            } finally {
                lock.rollback();
            }
        }
    }

    private static long deadline() {
        return System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
    }
}
