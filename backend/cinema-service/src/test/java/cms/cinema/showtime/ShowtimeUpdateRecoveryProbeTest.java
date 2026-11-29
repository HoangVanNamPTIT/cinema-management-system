package cms.cinema.showtime;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "CMS_CINEMA_UPDATE_PROBE_ID", matches = ".+")
class ShowtimeUpdateRecoveryProbeTest {
    @Test
    void admitsFixtureThroughRealCs08() {
        var id = UUID.fromString(System.getenv("CMS_CINEMA_UPDATE_PROBE_ID"));
        long showtime = Long.parseLong(System.getenv("CMS_CINEMA_UPDATE_PROBE_SHOWTIME"));
        long room = Long.parseLong(System.getenv("CMS_CINEMA_UPDATE_PROBE_ROOM"));
        long price = Long.parseLong(System.getenv("CMS_CINEMA_UPDATE_PROBE_PRICE"));
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(System.getenv("CMS_CINEMA_DB_URL"),
                "cms_cinema_app", System.getenv("CMS_CINEMA_DB_PASSWORD")));
        var requested = jdbc.queryForObject("SELECT movie_id,start_time FROM showtimes WHERE id=?",
                (row, index) -> new ShowtimeUpdateTransaction.Target(row.getLong(1), room,
                        row.getObject(2, LocalDateTime.class), price), showtime);
        var service = new ShowtimeUpdateTransaction(jdbc, JsonMapper.builder().build(), new CreateDatabaseDeadline(jdbc));
        assertEquals(id, service.admit(id, showtime, requested, BookingCoordinationTransport.workflowDeadline()).id());
        assertEquals("MUTATION_IN_PROGRESS:" + id, jdbc.queryForObject("""
                SELECT CONCAT(guard_state,':',active_operation_id) FROM showtimes WHERE id=?
                """, String.class, showtime));
    }
}
