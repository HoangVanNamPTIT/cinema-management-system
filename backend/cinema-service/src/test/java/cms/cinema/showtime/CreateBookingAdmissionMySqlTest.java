package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import cms.cinema.web.CinemaRequestException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.TransactionDefinition;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "CMS_CINEMA_PROBE_DB_URL", matches = ".+")
class CreateBookingAdmissionMySqlTest {
    @Test
    void persistsGuardAndFenceTogetherAndReplaysImmutableContextAfterReconnect() throws Exception {
        String url = System.getenv("CMS_CINEMA_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_cinema_migration",
                System.getenv("CMS_CINEMA_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_cinema_app", System.getenv("CMS_CINEMA_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        var tx = new TransactionTemplate(new DataSourceTransactionManager(source));
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        var service = new CreateBookingAdmission(jdbc, JsonMapper.builder().build());
        jdbc.update("INSERT INTO movies (id,title,duration_minutes,release_date,created_at,updated_at) VALUES (1,'Film',90,'2020-01-01',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        jdbc.update("INSERT INTO screening_rooms (id,name,row_count,column_count,has_showtime_history,created_at,updated_at) VALUES (1,'Room',1,2,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
        jdbc.update("""
                INSERT INTO showtimes (id,movie_id,room_id,start_time,end_time,ticket_price,status,schedule_version,
                  published_at,created_at,updated_at)
                VALUES (1,1,1,UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,UTC_TIMESTAMP(6)+INTERVAL 150 MINUTE,
                  100,'PUBLISHED',7,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        UUID operation = UUID.randomUUID();
        tx.executeWithoutResult(scope -> {
            assertEquals(1, service.admit(operation, 1, 7, 11, List.of(22L, 21L)).fence());
            scope.setRollbackOnly();
        });
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM coordination_operations", Integer.class));
        assertEquals(0L, jdbc.queryForObject("SELECT fencing_token FROM showtimes WHERE id=1", Long.class));
        assertThrows(CinemaRequestException.class, () -> tx.execute(
                scope -> service.admit(operation, 1, 6, 11, List.of(21L, 22L))));

        CreateBookingAdmission.Admission committed;
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<CreateBookingAdmission.Admission> submit = () -> {
                if (!gate.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Concurrent fixture did not start");
                }
                return tx.execute(scope -> service.admit(operation, 1, 7, 11, List.of(22L, 21L)));
            };
            var first = pool.submit(submit);
            var second = pool.submit(submit);
            gate.countDown();
            committed = first.get(10, TimeUnit.SECONDS);
            assertEquals(committed.fence(), second.get(10, TimeUnit.SECONDS).fence());
        }
        assertEquals("BOOKING_IN_PROGRESS", jdbc.queryForObject("SELECT guard_state FROM showtimes WHERE id=1", String.class));
        assertEquals(operation.toString(), jdbc.queryForObject("SELECT active_operation_id FROM showtimes WHERE id=1", String.class));
        var reconnected = new CreateBookingAdmission(new JdbcTemplate(source), JsonMapper.builder().build());
        var replay = tx.execute(scope -> reconnected.admit(operation, 1, 7, 11, List.of(21L, 22L)));
        assertEquals(committed.fence(), replay.fence());
        assertEquals(JsonMapper.builder().build().readTree(committed.context()),
                JsonMapper.builder().build().readTree(replay.context()));
        assertEquals("CS_SHOWTIME_NOT_FOUND", assertThrows(CinemaRequestException.class, () -> tx.execute(
                scope -> reconnected.admit(operation, 1, 7, 12, List.of(21L, 22L)))).getMessage());
        assertEquals("CS_COORDINATION_CONTEXT_MISMATCH", assertThrows(CinemaRequestException.class, () -> tx.execute(
                scope -> reconnected.admit(operation, 1, 7, 11, List.of(21L)))).getMessage());
        assertThrows(CinemaRequestException.class, () -> tx.execute(
                scope -> reconnected.admit(UUID.randomUUID(), 1, 7, 11, List.of(21L, 22L))));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM coordination_operations", Integer.class));
        jdbc.update("UPDATE showtimes SET fencing_token=2 WHERE id=1");
        assertEquals("CS_SHOWTIME_INCONSISTENT", assertThrows(CinemaRequestException.class, () -> tx.execute(
                scope -> reconnected.admit(operation, 1, 7, 11, List.of(21L, 22L)))).getMessage());
        var mapper = JsonMapper.builder().build();
        var completion = new CreateBookingCompletion(jdbc, mapper);
        var result = mapper.readTree("{\"resultType\":\"BOOKING_CREATED\",\"orderId\":42}");
        assertFalse(tx.<Boolean>execute(scope -> completion.complete(operation, 1, 7, 1, "COMPLETED", result)));
        jdbc.update("UPDATE showtimes SET fencing_token=1 WHERE id=1");
        assertFalse(tx.<Boolean>execute(scope -> completion.complete(operation, 1, 7, 1, "ABORTED",
                mapper.readTree("{\"resultType\":\"ABORTED\",\"reasonCode\":\"CO_SAFE_ABORTED\"}"))));
        tx.executeWithoutResult(scope -> {
            assertTrue(completion.complete(operation, 1, 7, 1, "COMPLETED", result));
            scope.setRollbackOnly();
        });
        assertEquals("BOOKING_IN_PROGRESS", jdbc.queryForObject("SELECT guard_state FROM showtimes WHERE id=1", String.class));
        assertTrue(tx.<Boolean>execute(scope -> completion.complete(operation, 1, 7, 1, "COMPLETED", result)));
        assertTrue(tx.<Boolean>execute(scope -> completion.complete(operation, 1, 7, 1, "COMPLETED", result)));
        assertEquals("IDLE", jdbc.queryForObject("SELECT guard_state FROM showtimes WHERE id=1", String.class));
    }
}
