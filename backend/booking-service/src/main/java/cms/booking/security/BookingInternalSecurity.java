package cms.booking.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

@Configuration(proxyBeanMethods = false)
public class BookingInternalSecurity {
    public static final String DEADLINE = BookingInternalSecurity.class.getName() + ".deadline";

    @Bean
    @Order(1)
    SecurityFilterChain bookingInternalChain(HttpSecurity http, DirectionalServiceCredentials credentials,
            BookingHttpProblems problems) throws Exception {
        var paths = PathPatternRequestMatcher.withDefaults();
        return http.securityMatchers(matchers -> matchers.requestMatchers(
                paths.matcher(GET, "/internal/v1/coordination-operations/{operationId}"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/booking-operations"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/cancellation-blocks"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/cancellation-processing"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/cancellation-completion"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/mutation-blocks"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/schedule-sync"),
                paths.matcher(POST, "/internal/v1/showtimes/{showtimeId}/mutation-completion"),
                paths.matcher(POST, "/internal/v1/coordination-operations/{operationId}/abort")))
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rules -> rules.anyRequest().authenticated())
                .addFilterBefore(new CinemaFilter(credentials.cinemaToBooking(), problems), AuthorizationFilter.class)
                .build();
    }

    private static final class CinemaFilter extends OncePerRequestFilter {
        private final byte[] token;
        private final BookingHttpProblems problems;

        CinemaFilter(String token, BookingHttpProblems problems) {
            this.token = token.getBytes(StandardCharsets.UTF_8);
            this.problems = problems;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            long started = System.nanoTime();
            var tokens = Collections.list(request.getHeaders("X-Service-Token"));
            if (tokens.isEmpty() && request.getHeader(HttpHeaders.AUTHORIZATION) == null) {
                problems.write(request, response, 401, "SYS_AUTHENTICATION_REQUIRED");
                return;
            }
            if (tokens.size() != 1 || request.getHeader(HttpHeaders.AUTHORIZATION) != null
                    || !MessageDigest.isEqual(token, tokens.getFirst().getBytes(StandardCharsets.UTF_8))) {
                problems.write(request, response, 403, "SYS_ACCESS_DENIED");
                return;
            }
            var budgets = Collections.list(request.getHeaders("X-Workflow-Budget-Ms"));
            if (budgets.size() != 1 || !budgets.getFirst().matches("[0-9]{1,4}")) {
                problems.write(request, response, 400, "SYS_INVALID_REQUEST");
                return;
            }
            int budget = Integer.parseInt(budgets.getFirst());
            if (budget < 1 || budget > 4000) {
                problems.write(request, response, 400, "SYS_INVALID_REQUEST");
                return;
            }
            request.setAttribute(DEADLINE, started + TimeUnit.MILLISECONDS.toNanos(budget));
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("CINEMA", null, List.of()));
            SecurityContextHolder.setContext(context);
            try {
                chain.doFilter(request, response);
            } finally {
                SecurityContextHolder.clearContext();
            }
        }
    }
}
