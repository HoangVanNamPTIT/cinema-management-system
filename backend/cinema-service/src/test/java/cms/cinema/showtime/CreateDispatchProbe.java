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
        try (var app = SpringApplication.run(CinemaServiceApplication.class,
                "--server.address=127.0.0.1", "--server.port=0", "--CMS_CINEMA_BOOKING_URL=")) {
            var dispatch = app.getBean(CreateBookingDispatch.class);
            var gate = new CountDownLatch(1);
            var id = UUID.fromString(args[1]);
            try (var pool = Executors.newFixedThreadPool(2)) {
                var tasks = java.util.stream.IntStream.range(0, 2).mapToObj(index -> pool.submit(() -> {
                    gate.await();
                    dispatch.submit(URI.create(args[0]), id, 1, 7, 1, List.of(222L), UUID.randomUUID(),
                            BookingCoordinationTransport.workflowDeadline());
                    return null;
                })).toList();
                gate.countDown();
                for (var task : tasks) {
                    task.get(10, TimeUnit.SECONDS);
                }
            }
            var jdbc = app.getBean(JdbcTemplate.class);
            var state = jdbc.queryForObject("SELECT guard_state FROM showtimes WHERE id=1", String.class);
            if (!"BOOKING_IN_PROGRESS".equals(state)) {
                throw new AssertionError("Ambiguous dispatch improperly released guard");
            }
            System.out.println("CMS_INITIAL_DISPATCH_GUARD_RETAINED");
        }
    }
}
