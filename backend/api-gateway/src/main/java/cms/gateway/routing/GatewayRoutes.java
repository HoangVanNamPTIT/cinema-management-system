package cms.gateway.routing;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;

@Configuration(proxyBeanMethods = false)
public class GatewayRoutes {
    private static final List<Rule> INVENTORY = List.of(
            new Rule("getConfirmedOrdersForShowtime", "booking", HttpMethod.GET, "/api/v1/admin/showtimes/{showtimeId}/confirmed-orders", Access.ADMIN, true),
            new Rule("getShowtimeSeats", "booking", HttpMethod.GET, "/api/v1/showtimes/{showtimeId}/seats", Access.PERSONAL, true),
            new Rule("createBookingOrder", "booking", HttpMethod.POST, "/api/v1/booking-orders", Access.PERSONAL, true),
            new Rule("getPersonalBookingOrders", "booking", HttpMethod.GET, "/api/v1/booking-orders", Access.PERSONAL, true),
            new Rule("getBookingOrderDetail", "booking", HttpMethod.GET, "/api/v1/booking-orders/{orderId}", Access.PERSONAL, true),
            new Rule("cancelBookingOrder", "booking", HttpMethod.POST, "/api/v1/booking-orders/{orderId}/cancel", Access.PERSONAL, true),
            new Rule("getBookingTicket", "booking", HttpMethod.GET, "/api/v1/booking-orders/{orderId}/ticket", Access.PERSONAL, true),
            new Rule("initiatePayment", "booking", HttpMethod.POST, "/api/v1/booking-orders/{orderId}/payments", Access.PERSONAL, true),
            new Rule("getAdminBookingOrders", "booking", HttpMethod.GET, "/api/v1/admin/booking-orders", Access.ADMIN, true),
            new Rule("getAdminBookingOrderDetail", "booking", HttpMethod.GET, "/api/v1/admin/booking-orders/{orderId}", Access.ADMIN, true),
            new Rule("getPublicMovies", "cinema", HttpMethod.GET, "/api/v1/movies", Access.PUBLIC, true),
            new Rule("getPublicMovie", "cinema", HttpMethod.GET, "/api/v1/movies/{movieId}", Access.PUBLIC, true),
            new Rule("createMovie", "cinema", HttpMethod.POST, "/api/v1/admin/movies", Access.ADMIN, true),
            new Rule("getAdminMovies", "cinema", HttpMethod.GET, "/api/v1/admin/movies", Access.ADMIN, true),
            new Rule("updateMovie", "cinema", HttpMethod.PUT, "/api/v1/admin/movies/{movieId}", Access.ADMIN, true),
            new Rule("getAdminMovie", "cinema", HttpMethod.GET, "/api/v1/admin/movies/{movieId}", Access.ADMIN, true),
            new Rule("hideMovie", "cinema", HttpMethod.POST, "/api/v1/admin/movies/{movieId}/hide", Access.ADMIN, true),
            new Rule("getAdminGenres", "cinema", HttpMethod.GET, "/api/v1/admin/genres", Access.ADMIN, true),
            new Rule("createGenre", "cinema", HttpMethod.POST, "/api/v1/admin/genres", Access.ADMIN, true),
            new Rule("updateGenre", "cinema", HttpMethod.PUT, "/api/v1/admin/genres/{genreId}", Access.ADMIN, true),
            new Rule("deleteGenre", "cinema", HttpMethod.DELETE, "/api/v1/admin/genres/{genreId}", Access.ADMIN, true),
            new Rule("createRoom", "cinema", HttpMethod.POST, "/api/v1/admin/rooms", Access.ADMIN, true),
            new Rule("getAdminRooms", "cinema", HttpMethod.GET, "/api/v1/admin/rooms", Access.ADMIN, true),
            new Rule("updateRoom", "cinema", HttpMethod.PUT, "/api/v1/admin/rooms/{roomId}", Access.ADMIN, true),
            new Rule("getRoomPhysicalSeats", "cinema", HttpMethod.GET, "/api/v1/admin/rooms/{roomId}/seats", Access.ADMIN, true),
            new Rule("getPublicShowtimes", "cinema", HttpMethod.GET, "/api/v1/showtimes", Access.PUBLIC, true),
            new Rule("createShowtime", "cinema", HttpMethod.POST, "/api/v1/admin/showtimes", Access.ADMIN, true),
            new Rule("getAdminShowtimes", "cinema", HttpMethod.GET, "/api/v1/admin/showtimes", Access.ADMIN, true),
            new Rule("updateShowtime", "cinema", HttpMethod.PUT, "/api/v1/admin/showtimes/{showtimeId}", Access.ADMIN, true),
            new Rule("publishShowtime", "cinema", HttpMethod.POST, "/api/v1/admin/showtimes/{showtimeId}/publish", Access.ADMIN, true),
            new Rule("cancelShowtime", "cinema", HttpMethod.POST, "/api/v1/admin/showtimes/{showtimeId}/cancel", Access.ADMIN, true),
            new Rule("getPersonalPaymentTransaction", "payment", HttpMethod.GET, "/api/v1/payment-transactions/{transactionId}", Access.PERSONAL, true),
            new Rule("getAdminPaymentTransactions", "payment", HttpMethod.GET, "/api/v1/admin/payment-transactions", Access.ADMIN, true),
            new Rule("getAdminPaymentTransaction", "payment", HttpMethod.GET, "/api/v1/admin/payment-transactions/{transactionId}", Access.ADMIN, true),
            new Rule("registerUser", "user", HttpMethod.POST, "/api/v1/auth/register", Access.PUBLIC, true),
            new Rule("loginUser", "user", HttpMethod.POST, "/api/v1/auth/login", Access.PUBLIC, true),
            new Rule("getCurrentUserProfile", "user", HttpMethod.GET, "/api/v1/users/me", Access.PERSONAL, true),
            new Rule("updateCurrentUserProfile", "user", HttpMethod.PUT, "/api/v1/users/me", Access.PERSONAL, false),
            new Rule("listUsers", "user", HttpMethod.GET, "/api/v1/admin/users", Access.ADMIN, true)
    );

    public static List<Rule> routes() {
        return INVENTORY.stream().filter(Rule::mvp).toList();
    }

    @Bean
    RouteLocator cmsRouteLocator(RouteLocatorBuilder builder, Environment environment) {
        var locations = new HashMap<String, URI>();
        var routes = builder.routes();
        var rules = routes();
        for (int index = 0; index < rules.size(); index++) {
            var rule = rules.get(index);
            int precedence = index;
            URI target = locations.computeIfAbsent(rule.service(),
                    name -> parseTarget(environment.getRequiredProperty(
                            "CMS_GATEWAY_" + name.toUpperCase(Locale.ROOT) + "_URL")));
            routes.route(rule.id(), route -> route.order(precedence).method(rule.method())
                    .and().path(false, rule.path()).uri(target));
        }
        return routes.build();
    }

    private static URI parseTarget(String value) {
        URI uri = URI.create(value);
        if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null
                || (!uri.getPath().isEmpty() && !"/".equals(uri.getPath()))) {
            throw new IllegalArgumentException("Gateway upstream must be an HTTP(S) origin");
        }
        return uri;
    }

    public enum Access {
        PUBLIC,
        PERSONAL,
        ADMIN
    }

    public record Rule(String id, String service, HttpMethod method, String path, Access access, boolean mvp) {
    }
}
