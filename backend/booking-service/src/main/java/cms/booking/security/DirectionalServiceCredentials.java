package cms.booking.security;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public final class DirectionalServiceCredentials {
    private final String bookingToCinema;
    private final String cinemaToBooking;
    private final String bookingToPayment;

    public DirectionalServiceCredentials(Environment environment) {
        this.bookingToCinema = required(environment, "CMS_SVC_BOOKING_TO_CINEMA_TOKEN");
        this.cinemaToBooking = required(environment, "CMS_SVC_CINEMA_TO_BOOKING_TOKEN");
        this.bookingToPayment = required(environment, "CMS_SVC_BOOKING_TO_PAYMENT_TOKEN");
        if (bookingToCinema.equals(cinemaToBooking)
                || bookingToCinema.equals(bookingToPayment)
                || cinemaToBooking.equals(bookingToPayment)) {
            throw new IllegalStateException("Directional service credentials must be distinct");
        }
    }

    public String bookingToCinema() {
        return bookingToCinema;
    }

    public String cinemaToBooking() {
        return cinemaToBooking;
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
