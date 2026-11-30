package cms.gateway.security;

import cms.gateway.routing.GatewayRoutes;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.oauth2.server.resource.web.server.authentication.ServerBearerTokenAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@EnableWebFluxSecurity
class GatewaySecurityConfiguration {
    @Bean
    SecurityWebFilterChain gatewaySecurity(ServerHttpSecurity http, ReactiveJwtDecoder userJwtDecoder,
                                           JsonMapper json) {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        var bearer = new ServerBearerTokenAuthenticationConverter();
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .requestCache(ServerHttpSecurity.RequestCacheSpec::disable)
                .authorizeExchange(access -> {
                    access.matchers(exchange -> GatewayIngressFilter.localManagement(exchange)
                            ? org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult.match()
                            : org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult.notMatch()).permitAll();
                    for (var rule : GatewayRoutes.routes()) {
                        var path = access.pathMatchers(rule.method(), rule.path());
                        switch (rule.access()) {
                            case PUBLIC -> path.permitAll();
                            case PERSONAL -> path.authenticated();
                            case ADMIN -> path.hasRole("ADMIN");
                        }
                    }
                    access.anyExchange().denyAll();
                })
                .oauth2ResourceServer(resource -> resource
                        .bearerTokenConverter(exchange -> {
                            var headers = exchange.getRequest().getHeaders().get(HttpHeaders.AUTHORIZATION);
                            if (headers == null) {
                                return Mono.empty();
                            }
                            if (headers.size() != 1) {
                                return Mono.error(new OAuth2AuthenticationException(new OAuth2Error("invalid_token")));
                            }
                            return bearer.convert(exchange).switchIfEmpty(
                                    Mono.error(new OAuth2AuthenticationException(new OAuth2Error("invalid_token"))));
                        })
                        .jwt(jwt -> jwt.jwtDecoder(userJwtDecoder)
                                .jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(converter)))
                        .authenticationEntryPoint((exchange, error) -> unauthorized(exchange, error, json))
                        .accessDeniedHandler((exchange, error) -> problem(exchange, HttpStatus.FORBIDDEN,
                                "SYS_ACCESS_DENIED", json)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((exchange, error) -> unauthorized(exchange, error, json))
                        .accessDeniedHandler((exchange, error) -> problem(exchange, HttpStatus.FORBIDDEN,
                                "SYS_ACCESS_DENIED", json)))
                .build();
    }

    private static Mono<Void> unauthorized(ServerWebExchange exchange, AuthenticationException failure,
                                           JsonMapper json) {
        boolean supplied = exchange.getRequest().getHeaders().get(HttpHeaders.AUTHORIZATION) != null;
        String code = !supplied ? "SYS_AUTHENTICATION_REQUIRED"
                : expired(failure) ? "SYS_TOKEN_EXPIRED" : "SYS_INVALID_TOKEN";
        exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        return problem(exchange, HttpStatus.UNAUTHORIZED, code, json);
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

    private static Mono<Void> problem(ServerWebExchange exchange, HttpStatus status, String code, JsonMapper json) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        var body = new Problem("about:blank", status.getReasonPhrase(), status.value(),
                "Request could not be completed.", exchange.getRequest().getPath().value(), code,
                Instant.now().truncatedTo(ChronoUnit.MICROS).toString(),
                response.getHeaders().getFirst("X-Correlation-ID"));
        return response.writeWith(Mono.fromSupplier(() -> response.bufferFactory().wrap(json.writeValueAsBytes(body))));
    }

    private record Problem(String type, String title, int status, String detail, String instance,
                           String code, String timestamp, String correlationId) {
    }
}
