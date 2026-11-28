package cms.booking.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "CMS_BOOKING_PROBE_DB_URL", matches = ".+")
class BookingCreateCutoffMySqlTest {
    @Test
    void preservesAtomicRejectionAndHistoricalReplay() {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var service = new BookingCreateCutoff(jdbc, JsonMapper.builder().build());
        var now = jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
        assertTrue(BookingCreateCutoff.beforeCutoff(now.minusNanos(1000), now.plusSeconds(300)));
        assertFalse(BookingCreateCutoff.beforeCutoff(now, now.plusSeconds(300)));
        assertFalse(BookingCreateCutoff.beforeCutoff(now.plusNanos(1000), now.plusSeconds(300)));

        var future = command(UUID.randomUUID(), 1, 2, now.plusHours(1), 1);
        assertNull(tx.execute(scope -> service.rejectIfPastCutoff(future)));
        var late = command(UUID.randomUUID(), 1, 2, now.plusMinutes(4), 1);
        tx.executeWithoutResult(scope -> {
            assertEquals("REJECTED", service.rejectIfPastCutoff(late).state());
            scope.setRollbackOnly();
        });
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM showtime_booking_controls", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM booking_coordination_operations", Integer.class));
        var stored = tx.execute(scope -> service.rejectIfPastCutoff(late));
        assertEquals("BK_SHOWTIME_NOT_ELIGIBLE", stored.result().path("errorCode").asString());
        assertEquals(2L, jdbc.queryForObject("SELECT highest_fencing_token FROM showtime_booking_controls", Long.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM booking_orders", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM showtime_seats", Integer.class));

        assertThrows(BookingCreateCutoff.Conflict.class, () -> tx.execute(scope ->
                service.rejectIfPastCutoff(command(UUID.randomUUID(), 1, 1, late.start(), 1))));
        assertThrows(BookingCreateCutoff.Conflict.class, () -> tx.execute(scope ->
                service.rejectIfPastCutoff(command(late.operationId(), 1, 2, late.start(), 2))));
        tx.execute(scope -> service.rejectIfPastCutoff(command(UUID.randomUUID(), 1, 3, late.start(), 1)));
        assertEquals(stored, tx.execute(scope -> service.rejectIfPastCutoff(late)));
        assertEquals(3L, jdbc.queryForObject("SELECT highest_fencing_token FROM showtime_booking_controls", Long.class));

        var start = now.plusHours(1);
        tx.executeWithoutResult(scope -> new InventoryInitialization(jdbc).initialize(
                new InventoryInitialization.Snapshot(2, 7, 1, start, start.plusMinutes(90), 1, 2,
                        List.of(new InventoryInitialization.Seat(11, 1, 1, "A1"),
                                new InventoryInitialization.Seat(12, 1, 2, "A2")))));
        long seat = jdbc.queryForObject("SELECT MIN(id) FROM showtime_seats WHERE showtime_id=2", Long.class);
        var create = new BookingCreateCutoff.Admission(UUID.randomUUID(), 2, 7, 1, 1, List.of(seat),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
        tx.executeWithoutResult(scope -> {
            assertEquals("COMPLETED", service.allocate(create).state());
            scope.setRollbackOnly();
        });
        assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=?", String.class, seat));
        var allocated = tx.execute(scope -> service.allocate(create));
        assertEquals("BOOKING_CREATED", allocated.result().path("resultType").asString());
        assertEquals(allocated, tx.execute(scope -> service.allocate(create)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM booking_orders", Integer.class));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM booking_items", Integer.class));
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=?", String.class, seat));
        var overlap = new BookingCreateCutoff.Admission(UUID.randomUUID(), 2, 7, 2, 2, List.of(seat, seat + 1),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
        assertEquals("BK_SEAT_UNAVAILABLE", tx.execute(scope -> service.allocate(overlap)).result().path("errorCode").asString());
        assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=?", String.class, seat + 1));
    }

    private static BookingCreateCutoff.Admission command(UUID id, long showtime, long fence,
            LocalDateTime start, long user) {
        return new BookingCreateCutoff.Admission(id, showtime, 7, fence, user, List.of(1L),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
    }
}
