package cms.booking.security;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

class DirectionalServiceCredentialsTest {
    private static final String BOOKING_TO_CINEMA = "CMS_SVC_BOOKING_TO_CINEMA_TOKEN";
    private static final String CINEMA_TO_BOOKING = "CMS_SVC_CINEMA_TO_BOOKING_TOKEN";
    private static final String BOOKING_TO_PAYMENT = "CMS_SVC_BOOKING_TO_PAYMENT_TOKEN";

    @Test
    void bindsOnlyTheOwnedDirections() {
        Map<String, Object> settings = settings();
        try (var context = context(settings)) {
            context.refresh();
            var credentials = context.getBean(DirectionalServiceCredentials.class);
            assertTrue(settings.get(BOOKING_TO_CINEMA).equals(credentials.bookingToCinema()));
            assertTrue(settings.get(CINEMA_TO_BOOKING).equals(credentials.cinemaToBooking()));
            assertTrue(settings.get(BOOKING_TO_PAYMENT).equals(credentials.bookingToPayment()));
        }
    }

    @Test
    void failsStartupForEachMissingOrBlankCredential() {
        for (String property : settings().keySet()) {
            Map<String, Object> missing = settings();
            missing.remove(property);
            try (var context = context(missing)) {
                assertThrows(BeanCreationException.class, context::refresh);
            }
            missing.put(property, " ");
            try (var context = context(missing)) {
                assertThrows(BeanCreationException.class, context::refresh);
            }
        }
    }

    @Test
    void failsStartupForReusedCredentials() {
        Map<String, Object> settings = settings();
        settings.put(BOOKING_TO_CINEMA, settings.get(CINEMA_TO_BOOKING));
        try (var context = context(settings)) {
            assertThrows(BeanCreationException.class, context::refresh);
        }
    }

    private static AnnotationConfigApplicationContext context(Map<String, Object> settings) {
        var context = new AnnotationConfigApplicationContext();
        var sources = context.getEnvironment().getPropertySources();
        sources.remove("systemEnvironment");
        sources.remove("systemProperties");
        sources.addFirst(new MapPropertySource("test-credentials", settings));
        context.register(DirectionalServiceCredentials.class);
        return context;
    }

    private static Map<String, Object> settings() {
        var random = new SecureRandom();
        var settings = new HashMap<String, Object>();
        for (String property : new String[] {BOOKING_TO_CINEMA, CINEMA_TO_BOOKING, BOOKING_TO_PAYMENT}) {
            byte[] token = new byte[32];
            random.nextBytes(token);
            settings.put(property, HexFormat.of().formatHex(token));
        }
        return settings;
    }
}
