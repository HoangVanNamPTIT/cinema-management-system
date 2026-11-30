package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "CMS_CINEMA_CANCEL_PROBE_ID", matches = ".+")
class ShowtimeCancellationRecoveryProbeTest {
    @Test
    void admitsCancellationForRunningRecoveryFixture() {
        var id = UUID.fromString(System.getenv("CMS_CINEMA_CANCEL_PROBE_ID"));
        long showtime = Long.parseLong(System.getenv("CMS_CINEMA_CANCEL_PROBE_SHOWTIME"));
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(System.getenv("CMS_CINEMA_DB_URL"),
                "cms_cinema_app", System.getenv("CMS_CINEMA_DB_PASSWORD")));
        var admission = new ShowtimeCancellationAdmission(jdbc, JsonMapper.builder().build(),
                new CreateDatabaseDeadline(jdbc));
        var result = admission.admit(id, showtime, BookingCoordinationTransport.workflowDeadline());
        assertEquals(id, result.operation());
        assertEquals(showtime, result.showtime());
        assertEquals("MUTATION_IN_PROGRESS:" + id, jdbc.queryForObject("""
                SELECT CONCAT(guard_state,':',active_operation_id) FROM showtimes WHERE id=?
                """, String.class, showtime));
        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM coordination_operations WHERE id=? AND operation_type='CANCEL_SHOWTIME'
                    AND schedule_version=? AND fencing_token=?
                """, Integer.class, id.toString(), result.version(), result.fence()));
    }
}
