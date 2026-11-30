package cms.booking.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class BookingHttpProblems {
    private static final Pattern CORRELATION_ID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final JsonMapper json;

    BookingHttpProblems(JsonMapper json) {
        this.json = json;
    }

    void unauthenticated(HttpServletRequest request, HttpServletResponse response, AuthenticationException failure)
            throws IOException {
        boolean supplied = request.getHeader(HttpHeaders.AUTHORIZATION) != null;
        String code = !supplied ? "SYS_AUTHENTICATION_REQUIRED"
                : expired(failure) ? "SYS_TOKEN_EXPIRED" : "SYS_INVALID_TOKEN";
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        write(request, response, 401, code);
    }

    public void write(HttpServletRequest request, HttpServletResponse response, int status, String code)
            throws IOException {
        String correlationId = correlationId(request);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setHeader("X-Correlation-ID", correlationId);
        json.writeValue(response.getOutputStream(), new Problem("about:blank",
                HttpStatus.valueOf(status).getReasonPhrase(), status, "Request could not be completed.",
                request.getRequestURI(), code, Instant.now().truncatedTo(ChronoUnit.MICROS).toString(), correlationId));
    }

    public String correlationId(HttpServletRequest request) {
        String value = request.getHeader("X-Correlation-ID");
        return value != null && CORRELATION_ID.matcher(value).matches() ? value : UUID.randomUUID().toString();
    }

    private static boolean expired(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof JwtValidationException validation
                    && validation.getErrors().stream().anyMatch(error -> "expired_token".equals(error.getErrorCode()))) {
                return true;
            }
        }
        return false;
    }

    private record Problem(String type, String title, int status, String detail, String instance,
                           String code, String timestamp, String correlationId) {
    }
}
