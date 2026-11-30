package cms.payment.transaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = PaymentTransactionsMySqlTest.Config.class)
@EnabledIfEnvironmentVariable(named = "CMS_PAYMENT_PROBE_DB_URL", matches = ".+")
class PaymentTransactionsMySqlTest {
    @Autowired PaymentAdmission admission;
    @Autowired PaymentOutcome outcome;
    @Autowired JdbcTemplate jdbc;

    @Test
    void workerFailureBacksOffAndTerminalRaceDoesNotRewriteOutcome() {
        var context = request(3, PaymentTransaction.Outcome.SUCCESS);
        var pending = admission.admit(context);
        var id = UUID.fromString(pending.transactionId());
        jdbc.update("""
                UPDATE payment_transactions SET processing_count=2147483647,next_processing_at=UTC_TIMESTAMP(6)
                WHERE id=?
                """, id.toString());
        var fault = mock(PaymentOutcome.class);
        doThrow(new IllegalStateException("fixture interruption")).when(fault).completeDue(id);
        doAnswer(call -> {
            outcome.deferDue(id);
            return null;
        }).when(fault).deferDue(id);
        new PaymentPendingWorker(jdbc, fault).processDue();
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM payment_transactions WHERE id=? AND status='PENDING'
                  AND processing_count=2147483647 AND completed_at IS NULL
                  AND next_processing_at=TIMESTAMPADD(SECOND,30,last_processing_at)
                """, Integer.class, id.toString()));
        outcome.complete(id);
        var terminal = admission.find(context.paymentAttemptId());
        outcome.deferDue(id);
        assertEquals(terminal, admission.find(context.paymentAttemptId()));
    }

    @Test
    void durableAdmissionConcurrentCompletionAndTerminalReplay() throws Exception {
        var request = request(1, PaymentTransaction.Outcome.SUCCESS);
        var admitted = race(() -> admission.admit(request));
        assertEquals(admitted.get(0), admitted.get(1));
        var id = UUID.fromString(admitted.getFirst().transactionId());
        assertEquals(PaymentTransaction.Status.PENDING, admission.find(request.paymentAttemptId()).status());

        var conflict = assertThrows(PaymentAdmission.Rejected.class,
                () -> admission.admit(request(1, PaymentTransaction.Outcome.FAILED)));
        assertEquals("PS_ORDER_PAYMENT_RESERVED", conflict.getMessage());
        var changed = new PaymentAdmission.Context(request.paymentAttemptId(), 1, 2, 100,
                request.outcome(), request.bookingAcceptedAt());
        assertEquals("PS_PAYMENT_CONTEXT_MISMATCH",
                assertThrows(PaymentAdmission.Rejected.class, () -> admission.admit(changed)).getMessage());

        for (var result : race(() -> outcome.complete(id))) {
            assertEquals(PaymentTransaction.Status.SUCCESS, result.orElseThrow());
        }
        var terminal = admission.admit(request);
        assertNotNull(terminal.completedAt());
        outcome.complete(id);
        assertEquals(terminal, admission.admit(request));

        var failure = request(2, PaymentTransaction.Outcome.FAILED);
        var pending = admission.admit(failure);
        outcome.complete(UUID.fromString(pending.transactionId()));
        assertEquals(PaymentTransaction.Status.FAILED, admission.admit(failure).status());
        assertEquals(PaymentTransaction.Status.PENDING,
                admission.admit(request(2, PaymentTransaction.Outcome.SUCCESS)).status());
    }

    private static PaymentAdmission.Context request(long order, PaymentTransaction.Outcome outcome) {
        return new PaymentAdmission.Context(UUID.randomUUID().toString(), order, 1, 100, outcome,
                Instant.parse("2026-11-28T00:00:00Z"));
    }

    private static <T> java.util.List<T> race(java.util.concurrent.Callable<T> task) throws Exception {
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> { gate.await(); return task.call(); });
            var second = pool.submit(() -> { gate.await(); return task.call(); });
            gate.countDown();
            return java.util.List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    @Import({PaymentAdmission.class, PaymentOutcome.class})
    static class Config {
        @Bean
        DriverManagerDataSource dataSource() {
            String url = System.getenv("CMS_PAYMENT_PROBE_DB_URL");
            Flyway.configure().dataSource(url, "cms_payment_migration",
                    System.getenv("CMS_PAYMENT_FLYWAY_PASSWORD")).load().migrate();
            return new DriverManagerDataSource(url, "cms_payment_app", System.getenv("CMS_PAYMENT_DB_PASSWORD"));
        }

        @Bean
        JdbcTemplate jdbcTemplate(DriverManagerDataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }

        @Bean
        DataSourceTransactionManager transactionManager(DriverManagerDataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }
}
