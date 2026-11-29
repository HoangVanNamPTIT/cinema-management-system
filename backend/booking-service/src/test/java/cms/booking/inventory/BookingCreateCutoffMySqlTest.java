package cms.booking.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.springframework.dao.DuplicateKeyException;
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
    void preservesAtomicRejectionAndHistoricalReplay() throws Exception {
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
        var projection = new CreateOrderProjection(jdbc);
        long orderId = allocated.result().path("orderId").asLong();
        assertTrue(projection.current(2, orderId, create.operationId()).isEmpty());
        assertTrue(projection.current(1, orderId, UUID.randomUUID()).isEmpty());
        var view = projection.current(1, orderId, create.operationId()).orElseThrow();
        var mapper = JsonMapper.builder().build();
        var serialized = mapper.readTree(mapper.writeValueAsString(view));
        assertEquals(13, serialized.size());
        assertEquals("PENDING_PAYMENT", serialized.path("status").asString());
        assertEquals(seat, serialized.path("seats").get(0).path("showtimeSeatId").asLong());
        assertEquals("A1", serialized.path("seats").get(0).path("seatCode").asString());
        assertEquals(view.createdAt().plusSeconds(300), view.expiresAt());
        assertEquals(view.createdAt().toString(), serialized.path("createdAt").asString());
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=?", String.class, seat));
        var overlap = new BookingCreateCutoff.Admission(UUID.randomUUID(), 2, 7, 2, 2, List.of(seat, seat + 1),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
        assertEquals("BK_SEAT_UNAVAILABLE", tx.execute(scope -> service.allocate(overlap)).result().path("errorCode").asString());
        assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=?", String.class, seat + 1));
        assertEquals(allocated, tx.execute(scope -> service.abort(create)));
        var absent = command(UUID.randomUUID(), 3, 4, start, 1);
        tx.executeWithoutResult(scope -> {
            assertEquals("ABORTED", service.abort(absent).state());
            scope.setRollbackOnly();
        });
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM showtime_booking_controls WHERE showtime_id=3", Integer.class));
        var aborted = tx.execute(scope -> service.abort(absent));
        assertEquals("CO_SAFE_ABORTED", aborted.result().path("reasonCode").asString());
        assertEquals(aborted, tx.execute(scope -> service.allocate(absent)));
        assertEquals(aborted, tx.execute(scope -> service.abort(absent)));
        assertEquals("BK_STALE_FENCING_TOKEN", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> tx.execute(scope -> service.abort(command(UUID.randomUUID(), 3, 3, start, 1)))).getMessage());
        assertEquals("BK_COORDINATION_BLOCK_CONFLICT", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> tx.execute(scope -> service.abort(command(UUID.randomUUID(), 3, 4, start, 1)))).getMessage());
        assertEquals("BK_COORDINATION_CONTEXT_MISMATCH", assertThrows(BookingCreateCutoff.Conflict.class,
                () -> tx.execute(scope -> service.abort(command(absent.operationId(), 3, 4, start, 2)))).getMessage());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM showtime_seats WHERE showtime_id=3", Integer.class));
        var racing = command(UUID.randomUUID(), 4, 6, start, 1);
        var gate = new CountDownLatch(1);
        var bothSawAbsent = new CyclicBarrier(2);
        var duplicateCount = new AtomicInteger();
        var racingJdbc = new JdbcTemplate(source) {
            @Override
            public int update(String sql, Object... args) {
                if (sql.contains("INSERT INTO showtime_booking_controls")) {
                    try {
                        bothSawAbsent.await(5, TimeUnit.SECONDS);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(interrupted);
                    } catch (java.util.concurrent.BrokenBarrierException | java.util.concurrent.TimeoutException failure) {
                        throw new IllegalStateException("Both requests must observe an absent control", failure);
                    }
                }
                return super.update(sql, args);
            }
        };
        var racingService = new BookingCreateCutoff(racingJdbc, JsonMapper.builder().build());
        Callable<BookingCreateCutoff.Terminal> request = () -> {
            assertTrue(gate.await(5, TimeUnit.SECONDS));
            try {
                return tx.execute(scope -> racingService.abort(racing));
            } catch (DuplicateKeyException collision) {
                duplicateCount.incrementAndGet();
                return tx.execute(scope -> racingService.reconcileInsertRace(racing));
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(request);
            var second = pool.submit(request);
            gate.countDown();
            assertEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, duplicateCount.get(), "One first-insert loser must reconcile after rollback");
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM booking_coordination_operations WHERE showtime_id=4", Integer.class));

        tx.executeWithoutResult(scope -> new InventoryInitialization(jdbc).initialize(
                new InventoryInitialization.Snapshot(5, 7, 1, start, start.plusMinutes(90), 1, 1,
                        List.of(new InventoryInitialization.Seat(51, 1, 1, "A1")))));
        long raceSeat = jdbc.queryForObject("SELECT id FROM showtime_seats WHERE showtime_id=5", Long.class);
        var competing = new BookingCreateCutoff.Admission(UUID.randomUUID(), 5, 7, 1, 1, List.of(raceSeat),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
        var compete = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var execution = pool.submit(() -> {
                assertTrue(compete.await(5, TimeUnit.SECONDS));
                return tx.execute(scope -> service.allocate(competing));
            });
            var abortion = pool.submit(() -> {
                assertTrue(compete.await(5, TimeUnit.SECONDS));
                return tx.execute(scope -> service.abort(competing));
            });
            compete.countDown();
            var winner = execution.get(10, TimeUnit.SECONDS);
            assertEquals(winner, abortion.get(10, TimeUnit.SECONDS));
            assertTrue(List.of("ABORTED", "COMPLETED").contains(winner.state()));
            boolean createdOrder = "COMPLETED".equals(winner.state());
            assertEquals(createdOrder ? 1 : 0, jdbc.queryForObject(
                    "SELECT COUNT(*) FROM booking_orders WHERE showtime_id=5", Integer.class));
            assertEquals(createdOrder ? "HELD" : "AVAILABLE", jdbc.queryForObject(
                    "SELECT status FROM showtime_seats WHERE id=?", String.class, raceSeat));
        }
    }

    @Test
    void lockWaitCrossesCutoffBeforeDurableDecision() throws Exception {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        var migration = new DriverManagerDataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD"));
        Flyway.configure().dataSource(migration).load().migrate();
        var observer = new JdbcTemplate(migration);
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var service = new BookingCreateCutoff(jdbc, JsonMapper.builder().build());
        var cutoff = clock(jdbc).plusSeconds(6);
        var start = cutoff.plusSeconds(300);
        tx.executeWithoutResult(scope -> new InventoryInitialization(jdbc).initialize(
                new InventoryInitialization.Snapshot(91, 7, 1, start, start.plusMinutes(90), 1, 1,
                        List.of(new InventoryInitialization.Seat(91, 1, 1, "A1")))));
        long seat = jdbc.queryForObject("SELECT id FROM showtime_seats WHERE showtime_id=91", Long.class);
        var create = new BookingCreateCutoff.Admission(UUID.randomUUID(), 91, 7, 4, 1, List.of(seat),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
        try (var lock = source.getConnection(); var pool = Executors.newSingleThreadExecutor()) {
            lock.setAutoCommit(false);
            try (var statement = lock.createStatement()) {
                statement.executeQuery("SELECT showtime_id FROM showtime_booking_controls WHERE showtime_id=91 FOR UPDATE").close();
                var blocked = pool.submit(() -> tx.execute(scope -> {
                    var result = service.allocate(create);
                    assertEquals("REJECTED", result.state());
                    return result;
                }));
                try {
                    boolean waiting = false;
                    while (clock(jdbc).isBefore(cutoff)) {
                        waiting = observer.queryForObject("""
                                SELECT COUNT(*) FROM performance_schema.data_lock_waits w
                                JOIN performance_schema.data_locks l ON l.ENGINE_LOCK_ID=w.REQUESTING_ENGINE_LOCK_ID
                                WHERE l.OBJECT_SCHEMA='booking_db' AND l.OBJECT_NAME='showtime_booking_controls'
                                """, Integer.class) > 0;
                        if (waiting) {
                            break;
                        }
                        Thread.sleep(40);
                    }
                    assertTrue(waiting && clock(jdbc).isBefore(cutoff), "Observe InnoDB row wait before cutoff");
                    while (!clock(jdbc).isAfter(cutoff)) {
                        Thread.sleep(40);
                    }
                    assertFalse(blocked.isDone(), "Allocation remains blocked past cutoff");
                } finally {
                    lock.rollback();
                }
                assertEquals("BK_SHOWTIME_NOT_ELIGIBLE",
                        blocked.get(10, TimeUnit.SECONDS).result().path("errorCode").asString());
            }
        }
        assertEquals(4L, jdbc.queryForObject(
                "SELECT highest_fencing_token FROM showtime_booking_controls WHERE showtime_id=91", Long.class));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM booking_coordination_operations WHERE showtime_id=91", Integer.class));
        var rollback = new BookingCreateCutoff.Admission(UUID.randomUUID(), 91, 7, 5, 1, List.of(seat),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
        tx.executeWithoutResult(scope -> {
            assertEquals("REJECTED", service.allocate(rollback).state());
            assertEquals(5L, jdbc.queryForObject(
                    "SELECT highest_fencing_token FROM showtime_booking_controls WHERE showtime_id=91", Long.class));
            scope.setRollbackOnly();
        });
        var result = tx.execute(scope -> service.allocate(create));
        assertEquals("BK_SHOWTIME_NOT_ELIGIBLE", result.result().path("errorCode").asString());
        assertEquals(result, tx.execute(scope -> service.allocate(create)));
        assertEquals(4L, jdbc.queryForObject(
                "SELECT highest_fencing_token FROM showtime_booking_controls WHERE showtime_id=91", Long.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM booking_coordination_operations
                WHERE showtime_id=91 AND fencing_token=4 AND operation_state='REJECTED' AND completed_at>=?
                """, Integer.class, cutoff));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM booking_orders WHERE showtime_id=91", Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM showtime_seats
                WHERE showtime_id=91 AND status='AVAILABLE' AND current_order_id IS NULL
                """, Integer.class));
    }

    private static LocalDateTime clock(JdbcTemplate jdbc) {
        return jdbc.queryForObject("SELECT UTC_TIMESTAMP(6)", (row, index) -> row.getObject(1, LocalDateTime.class));
    }

    private static BookingCreateCutoff.Admission command(UUID id, long showtime, long fence,
            LocalDateTime start, long user) {
        return new BookingCreateCutoff.Admission(id, showtime, 7, fence, user, List.of(1L),
                1, "Movie", 1, "Room", start, start.plusMinutes(90), 100);
    }
}
