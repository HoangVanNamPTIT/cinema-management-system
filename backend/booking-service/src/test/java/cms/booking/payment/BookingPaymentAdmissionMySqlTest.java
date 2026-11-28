package cms.booking.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.ignoreStubs;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.time.Instant;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.TransactionDefinition;

@EnabledIfEnvironmentVariable(named = "CMS_BOOKING_PROBE_DB_URL", matches = ".+")
class BookingPaymentAdmissionMySqlTest {
    @Test
    void rollsBackBothWritesAndCommitsConcurrentAdmissionOnce() throws Exception {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var transaction = new TransactionTemplate(new DataSourceTransactionManager(source));
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var service = new BookingPaymentAdmission(jdbc);
        seed(jdbc, 1);
        String key = "aaaaaaaa-0000-0000-0000-000000000001";
        transaction.executeWithoutResult(scope -> {
            assertTrue(service.admit(1, 1, key, "SUCCESS").created());
            assertEquals("PAYMENT_PROCESSING", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=1", String.class));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM payment_attempts WHERE order_id=1", Integer.class));
            scope.setRollbackOnly();
        });
        assertEquals("PENDING_PAYMENT", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=1", String.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM payment_attempts WHERE order_id=1", Integer.class));
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=1", String.class));

        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        java.util.concurrent.Callable<BookingPaymentAdmission.Admission> submit = () -> {
            ready.countDown();
            if (!start.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Concurrent admission fixture did not start");
            }
            return transaction.execute(scope -> service.admit(1, 1, key, "SUCCESS"));
        };
        BookingPaymentAdmission.Admission created;
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(submit);
            var second = pool.submit(submit);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            created = first.get(10, TimeUnit.SECONDS);
            var other = second.get(10, TimeUnit.SECONDS);
            assertNotEquals(created.created(), other.created());
            assertEquals(created.context(), other.context());
        }
        assertEquals("PAYMENT_PROCESSING", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=1", String.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM payment_attempts WHERE order_id=1 AND status='PROCESSING'
                    AND next_reconciliation_at=TIMESTAMPADD(SECOND,5,accepted_at)
                """, Integer.class));
        assertEquals(created.context(), transaction.execute(scope -> service.admit(1, 1, key, "SUCCESS")).context());
        assertRejected("BK_ORDER_NOT_FOUND", () -> transaction.execute(scope -> service.admit(1, 2, key, "SUCCESS")));
        assertRejected("BK_PAYMENT_CONTEXT_MISMATCH", () -> transaction.execute(scope -> service.admit(1, 1, key, "FAILED")));
        assertRejected("BK_PAYMENT_IN_PROGRESS", () -> transaction.execute(scope ->
                service.admit(1, 1, "aaaaaaaa-0000-0000-0000-000000000002", "SUCCESS")));
        assertRejected("SYS_VALIDATION_FAILED", () -> transaction.execute(scope ->
                service.admit(1, 1, "AAAAAAAA-0000-0000-0000-000000000001", "SUCCESS")));

        var outcome = new BookingPaymentOutcome(jdbc);
        var result = new PaymentRemote.Observation(PaymentRemote.Kind.SUCCESS, UUID.randomUUID(),
                Instant.now(), Instant.now());
        transaction.executeWithoutResult(scope -> outcome.apply(created.context(), result));
        transaction.executeWithoutResult(scope -> outcome.apply(created.context(), result));
        assertEquals("CONFIRMED", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=1", String.class));
        assertEquals("BOOKED", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=1", String.class));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM tickets WHERE order_id=1", Integer.class));
        assertEquals(result.transactionId().toString(), jdbc.queryForObject("""
                SELECT payment_transaction_id FROM payment_attempts
                WHERE order_id=1 AND status='SUCCESS' AND next_reconciliation_at IS NULL
                """, String.class));
    }

    @Test
    void failureRetainsOrReleasesSeatsAccordingToControlAndDeadline() throws Exception {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var transaction = new TransactionTemplate(new DataSourceTransactionManager(source));
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var admission = new BookingPaymentAdmission(jdbc);
        var outcome = new BookingPaymentOutcome(jdbc);
        for (long id : new long[]{2, 3, 4}) {
            seed(jdbc, id);
            var attempt = transaction.execute(scope -> admission.admit(id, 1, UUID.randomUUID().toString(), "FAILED"));
            if (id == 3) {
                String cancellation = UUID.randomUUID().toString();
                jdbc.update("""
                        UPDATE showtime_booking_controls
                        SET control_state='CANCELLATION_BLOCKED', active_operation_id=?, cancellation_operation_id=?,
                            cancellation_blocked_at=UTC_TIMESTAMP(6) WHERE showtime_id=?
                        """, cancellation, cancellation, id);
            }
            if (id >= 3) {
                jdbc.update("""
                        UPDATE booking_orders SET created_at=UTC_TIMESTAMP(6)-INTERVAL 10 MINUTE,
                            expires_at=UTC_TIMESTAMP(6)-INTERVAL 5 MINUTE WHERE id=?
                        """, id);
            }
            var result = new PaymentRemote.Observation(PaymentRemote.Kind.FAILED, UUID.randomUUID(),
                    Instant.now(), Instant.now());
            transaction.executeWithoutResult(scope -> outcome.apply(attempt.context(), result));
            transaction.executeWithoutResult(scope -> outcome.apply(attempt.context(), result));
            String expected = id == 2 ? "PENDING_PAYMENT" : id == 3 ? "CANCELLED" : "EXPIRED";
            assertEquals(expected, jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=?", String.class, id));
            assertEquals(id == 2 ? "HELD" : "AVAILABLE",
                    jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=?", String.class, id));
            assertEquals(id == 2 ? Long.valueOf(id) : null,
                    jdbc.queryForObject("SELECT current_order_id FROM showtime_seats WHERE id=?", Long.class, id));
            assertEquals(id == 3 ? "SHOWTIME_CANCELLED" : null,
                    jdbc.queryForObject("SELECT cancellation_reason FROM booking_orders WHERE id=?", String.class, id));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM tickets WHERE order_id=?", Integer.class, id));
            assertEquals(1, jdbc.queryForObject("""
                    SELECT COUNT(*) FROM payment_attempts WHERE order_id=? AND status='FAILED'
                      AND payment_transaction_id=? AND next_reconciliation_at IS NULL
                    """, Integer.class, id, result.transactionId().toString()));
        }
        seed(jdbc, 5);
        var pending = transaction.execute(scope -> admission.admit(5, 1, UUID.randomUUID().toString(), "SUCCESS"));
        var remote = mock(PaymentRemote.class);
        var recovery = new BookingPaymentRecovery(jdbc, remote, new BookingPaymentOutcome(jdbc) {
            @Override
            void apply(PaymentRemote.Context context, PaymentRemote.Observation observation) {
                transaction.executeWithoutResult(scope -> super.apply(context, observation));
            }
        });
        var origin = URI.create("http://127.0.0.1");
        var correlation = UUID.randomUUID();
        var id = pending.context().paymentAttemptId();
        jdbc.update("UPDATE payment_attempts SET next_reconciliation_at=UTC_TIMESTAMP(6) WHERE id=?", id.toString());
        assertEquals(java.util.List.of(id), recovery.dueAttempts());
        when(remote.query(eq(origin), eq(pending.context()), eq(null), eq(correlation), anyLong()))
                .thenReturn(new PaymentRemote.Observation(PaymentRemote.Kind.TIMEOUT, null, null, null));
        recovery.reconcile(origin, id, correlation, PaymentTransport.workflowDeadline());
        assertEquals("TIMEOUT", jdbc.queryForObject("SELECT last_observation FROM payment_attempts WHERE id=?",
                String.class, id.toString()));
        assertEquals("PAYMENT_PROCESSING", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=5", String.class));
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=5", String.class));
        verifyNoMoreInteractions(ignoreStubs(remote));

        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        org.mockito.Mockito.reset(remote);
        when(remote.query(eq(origin), eq(pending.context()), eq(null), eq(correlation), anyLong()))
                .thenAnswer(call -> {
                    entered.countDown();
                    assertTrue(release.await(5, TimeUnit.SECONDS));
                    return new PaymentRemote.Observation(PaymentRemote.Kind.NOT_FOUND, null, null, null);
                });
        var success = new PaymentRemote.Observation(PaymentRemote.Kind.SUCCESS, UUID.randomUUID(),
                Instant.now(), Instant.now());
        when(remote.execute(eq(origin), eq(pending.context()), eq(correlation), anyLong())).thenReturn(success);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() ->
                    recovery.reconcile(origin, id, correlation, PaymentTransport.workflowDeadline()));
            try {
                assertTrue(entered.await(5, TimeUnit.SECONDS));
                executor.submit(() -> recovery.reconcile(origin, id, correlation, PaymentTransport.workflowDeadline()))
                        .get(5, TimeUnit.SECONDS);
            } finally {
                release.countDown();
            }
            first.get(10, TimeUnit.SECONDS);
        }
        var sequence = org.mockito.Mockito.inOrder(remote);
        sequence.verify(remote).query(eq(origin), eq(pending.context()), eq(null), eq(correlation), anyLong());
        sequence.verify(remote).execute(eq(origin), eq(pending.context()), eq(correlation), anyLong());
        sequence.verifyNoMoreInteractions();
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM tickets WHERE order_id=5", Integer.class));
    }

    private static void seed(JdbcTemplate jdbc, long id) {
        jdbc.update("""
                INSERT INTO showtime_booking_controls (showtime_id,schedule_version,room_id,start_time,end_time,
                    inventory_initialized,created_at,updated_at)
                VALUES (?,1,1,UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,UTC_TIMESTAMP(6)+INTERVAL 2 HOUR,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """, id);
        jdbc.update("""
                INSERT INTO booking_orders (id,user_id,showtime_id,schedule_version,creation_operation_id,seat_count,
                    unit_price,total_amount,movie_id,movie_title,room_id,room_name,showtime_start,showtime_end,
                    created_at,expires_at,updated_at)
                VALUES (?,1,?,1,UUID(),1,100,100,1,'Movie',1,'Room',UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,
                    UTC_TIMESTAMP(6)+INTERVAL 2 HOUR,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)+INTERVAL 5 MINUTE,UTC_TIMESTAMP(6))
                """, id, id);
        jdbc.update("""
                INSERT INTO showtime_seats (id,showtime_id,physical_seat_id,seat_code,`row_number`,column_number,
                    status,current_order_id,created_at,updated_at)
                VALUES (?,?,1,'A1',1,1,'HELD',?,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """, id, id, id);
        jdbc.update("""
                INSERT INTO booking_items (order_id,showtime_id,showtime_seat_id,physical_seat_id,seat_code,`row_number`,column_number)
                VALUES (?,?,?,1,'A1',1,1)
                """, id, id, id);
    }

    @Test
    void cancellationAndExpirySerializeWithPaymentAndRollBackAtomically() throws Exception {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var holds = new BookingHoldRelease(jdbc);
        seed(jdbc, 6);
        seed(jdbc, 7);
        var admission = new BookingPaymentAdmission(jdbc);
        tx.executeWithoutResult(scope -> admission.admit(7, 1, UUID.randomUUID().toString(), "SUCCESS"));
        assertRejected("BK_ORDER_INVALID_STATE", () -> tx.executeWithoutResult(scope -> holds.cancel(7, 1)));
        tx.executeWithoutResult(scope -> {
            holds.cancel(6, 1);
            assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=6", String.class));
            scope.setRollbackOnly();
        });
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=6", String.class));
        assertEquals("PENDING_PAYMENT", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=6", String.class));
        try (var pool = Executors.newFixedThreadPool(2)) {
            var gate = new CountDownLatch(1);
            java.util.concurrent.Callable<Void> cancel = () -> {
                gate.await(5, TimeUnit.SECONDS);
                tx.executeWithoutResult(scope -> holds.cancel(6, 1));
                return null;
            };
            var first = pool.submit(cancel);
            var second = pool.submit(cancel);
            gate.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
        }
        assertEquals("USER_CANCELLED", jdbc.queryForObject(
                "SELECT cancellation_reason FROM booking_orders WHERE id=6", String.class));
        assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=6", String.class));
        seed(jdbc, 8);
        jdbc.update("""
                UPDATE booking_orders SET created_at=UTC_TIMESTAMP(6)-INTERVAL 5 MINUTE,
                       expires_at=UTC_TIMESTAMP(6) WHERE id IN (7,8)
                """);
        assertTrue(holds.due().contains(8L));
        assertRejected("BK_ORDER_INVALID_STATE", () -> tx.executeWithoutResult(scope -> holds.cancel(8, 1)));
        tx.executeWithoutResult(scope -> {
            holds.expire(7);
            holds.expire(8);
            holds.expire(8);
        });
        assertEquals("PAYMENT_PROCESSING", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=7", String.class));
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=7", String.class));
        assertEquals("EXPIRED", jdbc.queryForObject("SELECT status FROM booking_orders WHERE id=8", String.class));
        assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=8", String.class));

        seed(jdbc, 9);
        var admitted = new CountDownLatch(1);
        var cancelStarted = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var pay = pool.submit(() -> tx.executeWithoutResult(scope -> {
                admission.admit(9, 1, UUID.randomUUID().toString(), "SUCCESS");
                admitted.countDown();
                try {
                    assertTrue(cancelStarted.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(interrupted);
                }
            }));
            var cancel = pool.submit(() -> {
                assertTrue(admitted.await(5, TimeUnit.SECONDS));
                cancelStarted.countDown();
                assertRejected("BK_ORDER_INVALID_STATE", () -> tx.executeWithoutResult(scope -> holds.cancel(9, 1)));
                return null;
            });
            pay.get(10, TimeUnit.SECONDS);
            cancel.get(10, TimeUnit.SECONDS);
        }
        assertEquals("HELD", jdbc.queryForObject("SELECT status FROM showtime_seats WHERE id=9", String.class));
    }

    private static void assertRejected(String code, Runnable call) {
        assertEquals(code, assertThrows(BookingPaymentAdmission.Rejected.class, call::run).getMessage());
    }
}
