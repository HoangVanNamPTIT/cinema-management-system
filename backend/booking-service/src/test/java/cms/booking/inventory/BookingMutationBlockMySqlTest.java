package cms.booking.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
