package cms.cinema.showtime;

import java.net.URI;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class CreateBookingRecovery {
    private final JdbcTemplate jdbc;
    private final JsonMapper json;
    private final BookingCoordinationTransport transport;
    private final CreateBookingCompletion completion;
    private final String origin;

    CreateBookingRecovery(JdbcTemplate jdbc, JsonMapper json, BookingCoordinationTransport transport,
            CreateBookingCompletion completion, @Value("${CMS_CINEMA_BOOKING_URL:}") String origin) {
        this.jdbc = jdbc;
        this.json = json;
        this.transport = transport;
        this.completion = completion;
        this.origin = origin;
    }

    @Scheduled(fixedDelay = 5000)
    void recover() {
        if (origin.isBlank()) {
            return;
        }
        long deadline = BookingCoordinationTransport.workflowDeadline();
        var pending = jdbc.query("""
                SELECT o.id,o.showtime_id,o.schedule_version,o.fencing_token
                FROM coordination_operations o JOIN showtimes s ON s.id=o.showtime_id
                WHERE o.operation_type='CREATE_BOOKING' AND o.owner_service='BOOKING'
                  AND o.operation_state='IN_PROGRESS' AND o.next_recovery_at <= UTC_TIMESTAMP(6)
                  AND s.guard_state='BOOKING_IN_PROGRESS' AND s.active_operation_id=o.id
                  AND s.fencing_token=o.fencing_token AND s.schedule_version=o.schedule_version
                ORDER BY o.next_recovery_at,o.id LIMIT 10
                """, (row, index) -> new Pending(UUID.fromString(row.getString(1)),
                row.getLong(2), row.getLong(3), row.getLong(4)));
        for (var item : pending) {
            if (deadline - System.nanoTime() <= 100_000_000) {
                return;
            }
            if (!observe(item, deadline)) {
                defer(item);
            }
        }
    }

    private boolean observe(Pending item, long deadline) {
        var reply = transport.query(URI.create(origin), item.id(), UUID.randomUUID(), deadline);
        if (reply.status() != 200 || reply.failure() != null) {
            return false;
        }
        try {
            var body = json.readTree(reply.body());
            if (!item.id().toString().equals(body.path("operationId").asString())
                    || !matches(body.path("showtimeId"), item.showtime())
                    || !matches(body.path("scheduleVersion"), item.version())
                    || !matches(body.path("fencingToken"), item.fence())
                    || !"CREATE_BOOKING".equals(body.path("operationType").asString())
                    || !body.path("blockedAt").isNull()) {
                return false;
            }
            return completion.complete(item.id(), item.showtime(), item.version(), item.fence(),
                    body.path("operationState").asString(), body.path("result"));
        } catch (tools.jackson.core.JacksonException malformed) {
            return false;
        }
    }

    private static boolean matches(tools.jackson.databind.JsonNode node, long expected) {
        return node.isIntegralNumber() && node.canConvertToLong() && node.asLong() == expected;
    }

    private void defer(Pending item) {
        jdbc.update("""
                UPDATE coordination_operations o JOIN showtimes s ON s.id=o.showtime_id
                SET o.last_recovery_at=UTC_TIMESTAMP(6),
                    o.next_recovery_at=TIMESTAMPADD(SECOND,CASE o.recovery_count
                          WHEN 0 THEN 5 WHEN 1 THEN 10 WHEN 2 THEN 20 ELSE 30 END,UTC_TIMESTAMP(6)),
                    o.recovery_count=LEAST(CAST(o.recovery_count AS SIGNED)+1,2147483647)
                WHERE o.id=? AND o.operation_state='IN_PROGRESS' AND o.fencing_token=?
                  AND s.guard_state='BOOKING_IN_PROGRESS' AND s.active_operation_id=o.id
                  AND s.fencing_token=o.fencing_token AND s.schedule_version=o.schedule_version
                """, item.id().toString(), item.fence());
    }

    private record Pending(UUID id, long showtime, long version, long fence) {}
}
