package cms.cinema.showtime;

import cms.cinema.CinemaServiceApplication;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.SpringApplication;
import org.springframework.jdbc.core.JdbcTemplate;

// Runs only from the disposable integration probe's test classpath.
public final class CreateDispatchProbe {
    public static void main(String[] args) throws Exception {
        boolean recovery = args.length == 3 && "recover".equals(args[2]);
        try (var app = SpringApplication.run(CinemaServiceApplication.class,
                "--server.address=127.0.0.1", "--server.port=0",
                "--CMS_CINEMA_BOOKING_URL=" + (recovery ? args[0] : ""))) {
            var dispatch = app.getBean(CreateBookingDispatch.class);
            var jdbc = app.getBean(JdbcTemplate.class);
            var worker = app.getBean(CreateBookingRecovery.class);
            var gate = new CountDownLatch(1);
            var dispositions = new java.util.concurrent.ConcurrentLinkedQueue<CreateBookingDispatch.Disposition>();
            var id = UUID.fromString(args[1]);
            if (recovery) {
                jdbc.update("UPDATE coordination_operations SET next_recovery_at=UTC_TIMESTAMP(6) WHERE id=?", id.toString());
            }
            try (var pool = Executors.newFixedThreadPool(2)) {
                var tasks = java.util.stream.IntStream.range(0, 2).mapToObj(index -> pool.submit(() -> {
                    gate.await();
                    if (recovery) {
                        worker.recover();
                    } else {
                        var submitted = dispatch.submit(URI.create(args[0]), id, 1, 7, 1, List.of(222L), UUID.randomUUID(),
                                BookingCoordinationTransport.workflowDeadline());
                        if (!submitted.uncertain()) {
                            throw new AssertionError("Dropped response must retain uncertainty");
                        }
                        dispositions.add(submitted.admissionDisposition());
                    }
                    return null;
                })).toList();
                long started = System.nanoTime();
                gate.countDown();
                for (var task : tasks) {
                    task.get(10, TimeUnit.SECONDS);
                }
                long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
                if (!recovery && elapsed >= 4000) {
                    throw new AssertionError("CREATE dispatch exceeded its workflow deadline: " + elapsed);
                }
                System.out.println("CMS_CREATE_WORKFLOW_ELAPSED_MS=" + elapsed);
            }
            if (!recovery && (dispositions.size() != 2 || !dispositions.contains(CreateBookingDispatch.Disposition.NEW)
                    || !dispositions.contains(CreateBookingDispatch.Disposition.REPLAY))) {
                throw new AssertionError("Concurrent submissions must yield exactly one NEW and one REPLAY");
            }
            var state = jdbc.queryForObject("""
                    SELECT CONCAT(guard_state,':',fencing_token,':',active_operation_id IS NULL)
                    FROM showtimes WHERE id=1
                    """, String.class);
            if (recovery) {
                if (!"IDLE:1:1".equals(state) || !Boolean.TRUE.equals(jdbc.queryForObject("""
                        SELECT operation_state='COMPLETED' AND fencing_token=1 AND next_recovery_at IS NULL
                            AND terminal_result->>'$.resultType'='BOOKING_CREATED'
                        FROM coordination_operations WHERE id=?
                        """, Boolean.class, id.toString()))) {
                    throw new AssertionError("Concurrent recovery failed to release the matching guard");
                }
                System.out.println("CMS_CONCURRENT_RECOVERY_GUARD_RELEASED");
                return;
            }
            if (!"BOOKING_IN_PROGRESS:1:0".equals(state)) {
                throw new AssertionError("Ambiguous dispatch improperly released guard");
            }
            System.out.println("CMS_INITIAL_DISPATCH_GUARD_RETAINED");
        }
    }
}
