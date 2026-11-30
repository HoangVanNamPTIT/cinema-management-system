package cms.cinema.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;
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
class CinemaSecurityConfiguration {
    @Bean
    SecurityFilterChain cinemaSecurity(HttpSecurity http, JwtDecoder userJwtDecoder, CinemaHttpProblems problems)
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
                .authorizeHttpRequests(access -> access
                        .requestMatchers(request -> request.getLocalPort() == 8090
                                && "127.0.0.1".equals(request.getLocalAddr())
                                && "GET".equals(request.getMethod())
                                && (request.getRequestURI().startsWith("/actuator/health/")
                                    || request.getRequestURI().equals("/actuator/health")
                                    || request.getRequestURI().equals("/actuator/metrics")
                                    || request.getRequestURI().startsWith("/actuator/metrics/"))).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/movies", "/api/v1/movies/{movieId}",
                                "/api/v1/showtimes").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/movies", "/api/v1/admin/movies/{movieId}",
                                "/api/v1/admin/genres", "/api/v1/admin/rooms", "/api/v1/admin/rooms/{roomId}/seats",
                                "/api/v1/admin/showtimes").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/movies", "/api/v1/admin/movies/{movieId}/hide",
                                "/api/v1/admin/genres", "/api/v1/admin/rooms", "/api/v1/admin/showtimes",
                                "/api/v1/admin/showtimes/{showtimeId}/publish",
                                "/api/v1/admin/showtimes/{showtimeId}/cancel").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/admin/movies/{movieId}",
                                "/api/v1/admin/genres/{genreId}", "/api/v1/admin/rooms/{roomId}",
                                "/api/v1/admin/showtimes/{showtimeId}").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/admin/genres/{genreId}").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource.bearerTokenResolver(CinemaSecurityConfiguration::bearerToken)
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
