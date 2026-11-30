package cms.gateway.security;

import cms.gateway.routing.GatewayRoutes;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class GatewayIngressFilter implements WebFilter {
    private static final String CORRELATION_ID = "X-Correlation-ID";
    private static final Pattern UUID_PATTERN = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final List<Match> allowlist = GatewayRoutes.routes().stream()
            .map(route -> new Match(route.method(), PathPatternParser.defaultInstance.parse(route.path())))
            .toList();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        var request = exchange.getRequest();
        if (localManagement(exchange)) {
            return chain.filter(exchange);
        }
        String supplied = request.getHeaders().getFirst(CORRELATION_ID);
        String correlationId = supplied != null && UUID_PATTERN.matcher(supplied).matches()
                ? supplied : UUID.randomUUID().toString();
        exchange.getResponse().getHeaders().set(CORRELATION_ID, correlationId);
        var applicationPath = request.getPath().pathWithinApplication();
        if (allowlist.stream().noneMatch(rule -> rule.method().equals(request.getMethod())
                && rule.path().matches(applicationPath))) {
            exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
            return exchange.getResponse().setComplete();
        }

        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(CORRELATION_ID, correlationId);
            return Mono.empty();
        });
        var sanitized = request.mutate().headers(headers -> {
            headers.remove("X-Service-Token");
            headers.remove("X-Workflow-Budget-Ms");
            headers.set(CORRELATION_ID, correlationId);
        }).build();
        return chain.filter(exchange.mutate().request(sanitized).build());
    }

    static boolean localManagement(ServerWebExchange exchange) {
        var request = exchange.getRequest();
        var local = request.getLocalAddress();
        String path = request.getPath().pathWithinApplication().value();
        return local != null && local.getPort() == 8090 && local.getAddress().isLoopbackAddress()
                && HttpMethod.GET.equals(request.getMethod())
                && (path.equals("/actuator/health") || path.startsWith("/actuator/health/")
                    || path.equals("/actuator/metrics") || path.startsWith("/actuator/metrics/"));
    }

    private record Match(HttpMethod method, PathPattern path) {
    }
}
