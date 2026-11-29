package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cms.cinema.web.CinemaRequestException;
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

@EnabledIfEnvironmentVariable(named = "CMS_CINEMA_PROBE_DB_URL", matches = ".+")
class ShowtimeCancellationAdmissionMySqlTest {
    @Test
    void persistsGuardAndReplaysSameOperationAfterReconnecting() throws Exception {
        String url = System.getenv("CMS_CINEMA_PROBE_DB_URL");
        Flyway.configure().dataSource(url, "cms_cinema_migration",
                System.getenv("CMS_CINEMA_FLYWAY_PASSWORD")).load().migrate();
        var source = new DriverManagerDataSource(url, "cms_cinema_app", System.getenv("CMS_CINEMA_DB_PASSWORD"));
        var jdbc = new JdbcTemplate(source);
        jdbc.update("""
                INSERT INTO movies(id,title,duration_minutes,release_date,created_at,updated_at)
                VALUES (20,'Film',90,'2020-01-01',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO screening_rooms(id,name,row_count,column_count,has_showtime_history,created_at,updated_at)
                VALUES (20,'Cancellation Room',1,1,TRUE,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        jdbc.update("""
                INSERT INTO showtimes(id,movie_id,room_id,start_time,end_time,ticket_price,schedule_version,
                    created_at,updated_at)
                VALUES (20,20,20,UTC_TIMESTAMP(6)+INTERVAL 1 HOUR,UTC_TIMESTAMP(6)+INTERVAL 150 MINUTE,
                    100,7,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
                """);
        var service = new ShowtimeCancellationAdmission(jdbc, JsonMapper.builder().build(), new CreateDatabaseDeadline(jdbc));
        var id = UUID.randomUUID();
        var barrier = new CyclicBarrier(2);
        ShowtimeCancellationAdmission.Admission first;
        try (var threads = Executors.newFixedThreadPool(2)) {
            var a = threads.submit(() -> {
                barrier.await(2, TimeUnit.SECONDS);
                return service.admit(id, 20, deadline());
            });
            var b = threads.submit(() -> {
                barrier.await(2, TimeUnit.SECONDS);
                return service.admit(id, 20, deadline());
            });
            first = a.get(6, TimeUnit.SECONDS);
            assertEquals(first, b.get(6, TimeUnit.SECONDS));
        }
        assertEquals(1, first.fence());
        assertEquals(7, first.version());
        var restartedJdbc = new JdbcTemplate(source);
        var restarted = new ShowtimeCancellationAdmission(restartedJdbc, JsonMapper.builder().build(),
                new CreateDatabaseDeadline(restartedJdbc));
        assertEquals(first, restarted.admit(id, 20, deadline()));
        assertEquals("CS_COORDINATION_GUARD_BUSY", assertThrows(CinemaRequestException.class,
                () -> restarted.admit(UUID.randomUUID(), 20, deadline())).getMessage());
        assertEquals("DRAFT:MUTATION_IN_PROGRESS:1:" + id, jdbc.queryForObject("""
                SELECT CONCAT(status,':',guard_state,':',fencing_token,':',active_operation_id)
                FROM showtimes WHERE id=20
                """, String.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM coordination_operations WHERE showtime_id=20 AND operation_type='CANCEL_SHOWTIME'
                    AND owner_service='CINEMA' AND operation_state='IN_PROGRESS'
                    AND JSON_TYPE(JSON_EXTRACT(operation_context,'$.controlMetadata.abortIntent'))='NULL'
                """, Integer.class));
    }

    private static long deadline() {
        return System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
    }
}
