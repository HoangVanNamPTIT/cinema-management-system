package cms.booking.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

@EnabledIfEnvironmentVariable(named = "CMS_BOOKING_PROBE_DB_URL", matches = ".+")
class BookingPaymentAdmissionMySqlTest {
    @Test
    void commitsAttemptAndOrderOnceAndChecksOwnershipBeforeReplay() {
        String url = System.getenv("CMS_BOOKING_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_booking_migration",
                System.getenv("CMS_BOOKING_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_booking_app", System.getenv("CMS_BOOKING_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var transaction = new TransactionTemplate(new DataSourceTransactionManager(source));
        var service = new BookingPaymentAdmission(jdbc);
        jdbc.update("""
                INSERT INTO showtime_booking_controls (showtime_id,schedule_version,room_id,start_time,end_time,
                    inventory_initialized,created_at,updated_at)
                VALUES (1,1,1,UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,UTC_TIMESTAMP(6)+INTERVAL 2 HOUR,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO booking_orders (id,user_id,showtime_id,schedule_version,creation_operation_id,seat_count,
                    unit_price,total_amount,movie_id,movie_title,room_id,room_name,showtime_start,showtime_end,
                    created_at,expires_at,updated_at)
                VALUES (1,1,1,1,UUID(),1,100,100,1,'Movie',1,'Room',UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,
                    UTC_TIMESTAMP(6)+INTERVAL 2 HOUR,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6)+INTERVAL 5 MINUTE,UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO showtime_seats (id,showtime_id,physical_seat_id,seat_code,`row_number`,column_number,
                    status,current_order_id,created_at,updated_at)
                VALUES (1,1,1,'A1',1,1,'HELD',1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO booking_items (order_id,showtime_id,showtime_seat_id,physical_seat_id,seat_code,`row_number`,column_number)
                VALUES (1,1,1,1,'A1',1,1)
                """);
        String key = "aaaaaaaa-0000-0000-0000-000000000001";
        var created = transaction.execute(scope -> service.admit(1, 1, key, "SUCCESS"));
        assertTrue(created.created());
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
    }

    private static void assertRejected(String code, Runnable call) {
        assertEquals(code, assertThrows(BookingPaymentAdmission.Rejected.class, call::run).getMessage());
    }
}
