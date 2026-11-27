package cms.payment.security;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public final class DirectionalServiceCredentials {
    private final String bookingToPayment;

    public DirectionalServiceCredentials(Environment environment) {
        this.bookingToPayment = required(environment, "CMS_SVC_BOOKING_TO_PAYMENT_TOKEN");
    }

    public String bookingToPayment() {
        return bookingToPayment;
    }

    private static String required(Environment environment, String name) {
        String token = environment.getProperty(name);
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Missing directional service credential: " + name);
        }
        return token;
    }
}
