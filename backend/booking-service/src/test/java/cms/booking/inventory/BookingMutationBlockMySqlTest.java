package cms.booking.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;
import java.util.List;
import java.time.LocalDateTime;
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
class BookingMutationBlockMySqlTest {
    @Test
    void preservesFenceOwnershipAndSkipsSynchronizationOnlyForNoOp() throws Exception {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var block = service(jdbc);
        var noOp = new BookingMutationBlock.Command(UUID.randomUUID(), 201, 7, 3, 7);
        var barrier = new CyclicBarrier(2);
        try (var threads = Executors.newFixedThreadPool(2)) {
            var first = threads.submit(() -> {
                barrier.await(3, TimeUnit.SECONDS);
                return block.establish(noOp, deadline());
            });
            var second = threads.submit(() -> {
                barrier.await(3, TimeUnit.SECONDS);
                return block.establish(noOp, deadline());
            });
            var outcome = first.get(6, TimeUnit.SECONDS);
            assertEquals("BLOCK_ESTABLISHED", outcome.state());
            assertEquals(outcome, second.get(6, TimeUnit.SECONDS));
        }
        var restarted = service(new JdbcTemplate(source));
        assertEquals("BLOCK_ESTABLISHED", restarted.establish(noOp, deadline()).state());
        var stale = new BookingMutationBlock.Command(UUID.randomUUID(), 201, 7, 2, 7);
        assertEquals("BK_STALE_FENCING_TOKEN", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> restarted.establish(stale, deadline())).getMessage());
        var changed = new BookingMutationBlock.Command(noOp.id(), 201, 7, 3, 8);
        assertEquals("BK_COORDINATION_CONTEXT_MISMATCH", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> restarted.establish(changed, deadline())).getMessage());
        var done = restarted.completeFromCommittedCinema(noOp, deadline());
        assertEquals("COMPLETED", done.state());
        assertEquals(7, done.result().path("targetScheduleVersion").asLong());
        assertReplay(done, restarted.establish(noOp, deadline()));
        assertReplay(done, restarted.completeFromCommittedCinema(noOp, deadline()));
        assertEquals("OPEN:7:3:0", jdbc.queryForObject("""
                SELECT CONCAT(control_state,':',schedule_version,':',highest_fencing_token,':',inventory_initialized)
                FROM showtime_booking_controls WHERE showtime_id=201
                """, String.class));

        var actual = new BookingMutationBlock.Command(UUID.randomUUID(), 202, 7, 4, 8);
        restarted.establish(actual, deadline());
        assertEquals("BK_COORDINATION_INVALID_STATE", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> restarted.completeFromCommittedCinema(actual, deadline())).getMessage());
        assertEquals("MUTATION_BLOCKED", jdbc.queryForObject(
                "SELECT control_state FROM showtime_booking_controls WHERE showtime_id=202", String.class));
        var start = LocalDateTime.of(2080, 1, 1, 0, 0);
        var layout = List.of(new InventoryInitialization.Seat(50, 1, 1, "A1"));
        var snapshot = new BookingMutationBlock.Sync(1, "Film", 50, "Room", start, start.plusHours(1), 100, 1, 1, layout);
        restarted.synchronizeFromCommittedCinema(actual, snapshot, deadline());
        assertEquals("MUTATION_BLOCKED:8:50:0", jdbc.queryForObject("""
                SELECT CONCAT(control_state,':',schedule_version,':',room_id,':',inventory_initialized)
                FROM showtime_booking_controls WHERE showtime_id=202
                """, String.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM showtime_seats WHERE showtime_id=202", Integer.class));
        var afterReconnect = service(new JdbcTemplate(source));
        afterReconnect.synchronizeFromCommittedCinema(actual, snapshot, deadline());
        assertEquals("COMPLETED", afterReconnect.completeFromCommittedCinema(actual, deadline()).state());
        afterReconnect.synchronizeFromCommittedCinema(actual, snapshot, deadline());

        var sameRoom = new BookingMutationBlock.Command(UUID.randomUUID(), 204, 7, 6, 8);
        var crossRoom = new BookingMutationBlock.Command(UUID.randomUUID(), 205, 7, 7, 8);
        jdbc.update("""
                INSERT INTO showtime_booking_controls(showtime_id,schedule_version,room_id,start_time,end_time,
                    inventory_initialized,created_at,updated_at)
                VALUES (204,7,50,?,?,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                       (205,7,40,?,?,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                       (206,7,40,?,?,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """, start, start.plusHours(1), start, start.plusHours(1), start, start.plusHours(1));
        jdbc.update("""
                INSERT INTO showtime_seats(id,showtime_id,physical_seat_id,seat_code,`row_number`,column_number,created_at,updated_at)
                VALUES(400,204,50,'A1',1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                      (401,205,40,'A1',1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)),
                      (402,206,40,'A1',1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        restarted.establish(sameRoom, deadline());
        restarted.synchronizeFromCommittedCinema(sameRoom, snapshot, deadline());
        assertEquals(400L, jdbc.queryForObject("SELECT id FROM showtime_seats WHERE showtime_id=204", Long.class));
        restarted.establish(crossRoom, deadline());
        restarted.synchronizeFromCommittedCinema(crossRoom, snapshot, deadline());
        var replacement = jdbc.queryForObject("SELECT id FROM showtime_seats WHERE showtime_id=205", Long.class);
        org.junit.jupiter.api.Assertions.assertNotEquals(401L, replacement);
        afterReconnect.synchronizeFromCommittedCinema(crossRoom, snapshot, deadline());
        assertEquals(replacement, jdbc.queryForObject("SELECT id FROM showtime_seats WHERE showtime_id=205", Long.class));
        assertEquals("50:MUTATION_BLOCKED:8", jdbc.queryForObject("""
                SELECT CONCAT(room_id,':',control_state,':',schedule_version)
                FROM showtime_booking_controls WHERE showtime_id=205
                """, String.class));
        var rollback = new BookingMutationBlock.Command(UUID.randomUUID(), 206, 7, 8, 8);
        restarted.establish(rollback, deadline());
        var failingJdbc = new JdbcTemplate(source) {
            @Override
            public int update(String sql, Object... args) {
                if (sql.contains("INSERT INTO showtime_seats")) {
                    assertEquals(0, queryForObject("SELECT COUNT(*) FROM showtime_seats WHERE showtime_id=206",
                            Integer.class));
                    throw new org.springframework.dao.DataIntegrityViolationException("Forced replacement failure");
                }
                return super.update(sql, args);
            }
        };
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class,
                () -> service(failingJdbc).synchronizeFromCommittedCinema(rollback, snapshot, deadline()));
        assertEquals("40:MUTATION_BLOCKED:7", jdbc.queryForObject("""
                SELECT CONCAT(room_id,':',control_state,':',schedule_version)
                FROM showtime_booking_controls WHERE showtime_id=206
                """, String.class));
        assertEquals(402L, jdbc.queryForObject("SELECT id FROM showtime_seats WHERE showtime_id=206", Long.class));

        jdbc.update("""
                INSERT INTO showtime_booking_controls(showtime_id,schedule_version,created_at,updated_at)
                VALUES (203,7,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO booking_orders(user_id,showtime_id,schedule_version,creation_operation_id,status,seat_count,
                    unit_price,total_amount,movie_id,movie_title,room_id,room_name,showtime_start,showtime_end,
                    created_at,expires_at,expired_at,updated_at)
                VALUES(1,203,7,UUID(),'EXPIRED',1,1,1,1,'Film',1,'Room',UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,
                    UTC_TIMESTAMP(6)+INTERVAL 2 HOUR,UTC_TIMESTAMP(6)-INTERVAL 5 MINUTE,UTC_TIMESTAMP(6),
                    UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        var historical = new BookingMutationBlock.Command(UUID.randomUUID(), 203, 7, 5, 7);
        var rejection = restarted.establish(historical, deadline());
        assertEquals("REJECTED", rejection.state());
        assertEquals("BK_SHOWTIME_HAS_BOOKING_HISTORY", rejection.result().path("errorCode").asString());
        assertEquals(rejection, restarted.establish(historical, deadline()));
        assertEquals("OPEN:5", jdbc.queryForObject("""
                SELECT CONCAT(control_state,':',highest_fencing_token)
                FROM showtime_booking_controls WHERE showtime_id=203
                """, String.class));
    }

    private static void assertReplay(BookingMutationBlock.Outcome expected, BookingMutationBlock.Outcome actual) {
        assertEquals(expected.state(), actual.state());
        assertEquals(expected.result().toString(), actual.result().toString());
    }

    private static BookingMutationBlock service(JdbcTemplate jdbc) {
        return new BookingMutationBlock(jdbc, JsonMapper.builder().build(), new CreateDatabaseDeadline(jdbc));
    }

    private static long deadline() {
        return System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
    }
}
