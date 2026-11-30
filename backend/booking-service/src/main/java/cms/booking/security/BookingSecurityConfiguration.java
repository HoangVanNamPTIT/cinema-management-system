package cms.booking.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
class BookingSecurityConfiguration {
    @Bean
    SecurityFilterChain bookingSecurity(HttpSecurity http, JwtDecoder userJwtDecoder, BookingHttpProblems problems,
            @Value("${cms.create.ingress.enabled:false}") boolean createEnabled)
            throws Exception {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        var jwt = new JwtAuthenticationConverter();
        jwt.setJwtGrantedAuthoritiesConverter(roles);
        return http
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/**"))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(access -> {
                        access.requestMatchers(request -> request.getLocalPort() == 8090
                                && "127.0.0.1".equals(request.getLocalAddr())
                                && "GET".equals(request.getMethod())
                                && (request.getRequestURI().startsWith("/actuator/health/")
                                    || request.getRequestURI().equals("/actuator/health")
                                    || request.getRequestURI().equals("/actuator/metrics")
                                    || request.getRequestURI().startsWith("/actuator/metrics/"))).permitAll();
                    if (createEnabled) {
                        access.requestMatchers(HttpMethod.POST, "/api/v1/booking-orders").authenticated();
                    }
                    access
                        .requestMatchers(HttpMethod.POST, "/api/v1/booking-orders/{orderId}/payments",
                                "/api/v1/booking-orders/{orderId}/cancel").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/showtimes/{showtimeId}/seats",
                                "/api/v1/booking-orders", "/api/v1/booking-orders/{orderId}",
                                "/api/v1/booking-orders/{orderId}/ticket").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/booking-orders",
                                "/api/v1/admin/booking-orders/{orderId}",
                                "/api/v1/admin/showtimes/{showtimeId}/confirmed-orders").hasRole("ADMIN")
                        .anyRequest().denyAll();
                })
                .oauth2ResourceServer(resource -> resource.bearerTokenResolver(BookingSecurityConfiguration::bearerToken)
                        .jwt(jwtSpec -> jwtSpec.decoder(userJwtDecoder).jwtAuthenticationConverter(jwt))
                        .authenticationEntryPoint(problems::unauthenticated)
                        .accessDeniedHandler((request, response, failure) -> problems.write(request, response, 403,
                                "SYS_ACCESS_DENIED")))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(problems::unauthenticated)
                        .accessDeniedHandler((request, response, failure) -> problems.write(request, response, 403,
                                "SYS_ACCESS_DENIED")))
                .build();
    }

    private static String bearerToken(HttpServletRequest request) {
        List<String> headers = Collections.list(request.getHeaders(HttpHeaders.AUTHORIZATION));
        if (headers.isEmpty()) {
            return null;
        }
        if (headers.size() != 1) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
        }
        String token = new DefaultBearerTokenResolver().resolve(request);
        if (token == null) {
            throw new OAuth2AuthenticationException(new OAuth2Error("invalid_token"));
        }
        return token;
    }
}
