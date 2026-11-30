package cms.booking.inventory;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
class CinemaCircuit {
    private final CircuitBreaker breaker;

    CinemaCircuit(CircuitBreakerRegistry registry) {
        breaker = registry.circuitBreaker("CB01", CircuitBreakerConfig.custom()
                .slidingWindowSize(10).minimumNumberOfCalls(5).failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10)).permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .slowCallRateThreshold(100).slowCallDurationThreshold(Duration.ofMillis(800))
                .ignoreException(error -> error instanceof Ignored
                        || error instanceof BookingInventoryController.Problem problem && problem.ignoredByBreaker())
                .build());
    }

    <T> T call(Supplier<T> request) {
        return breaker.executeSupplier(request);
    }

    static final class Ignored extends RuntimeException {}
    static final class Technical extends RuntimeException {
        private final CreateResponseMapping.Reply response;

        Technical() {
            this(CreateResponseMapping.beforeAdmission(null));
        }

        Technical(CreateResponseMapping.Reply response) {
            this.response = response;
        }

        CreateResponseMapping.Reply response() {
            return response;
        }
    }
}
