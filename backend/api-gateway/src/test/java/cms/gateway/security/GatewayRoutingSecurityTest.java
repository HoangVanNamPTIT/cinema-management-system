package cms.gateway.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cms.gateway.ApiGatewayApplication;
import cms.gateway.routing.GatewayRoutes;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.reactive.context.ReactiveWebServerApplicationContext;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class GatewayRoutingSecurityTest {
    @TempDir
    Path directory;

    @Test
    void authorizesExactRoutesAndStripsUntrustedInternalHeaders() throws Exception {
        var pairGenerator = KeyPairGenerator.getInstance("RSA");
        pairGenerator.initialize(2048);
        var pair = pairGenerator.generateKeyPair();
        var key = new RSAKey.Builder((RSAPublicKey) pair.getPublic()).privateKey(pair.getPrivate()).build();
        var signer = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        var pem = Files.writeString(directory.resolve("public.pem"), "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(pair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n");

        var booking = upstream("booking");
        var cinema = upstream("cinema");
        try (var context = new SpringApplicationBuilder(ApiGatewayApplication.class)
                .properties("server.port=0", "server.address=127.0.0.1",
                        "CMS_JWT_PUBLIC_KEY_PATH=" + pem,
                        "CMS_GATEWAY_BOOKING_URL=" + url(booking),
                        "CMS_GATEWAY_CINEMA_URL=" + url(cinema),
                        "CMS_GATEWAY_PAYMENT_URL=" + url(cinema),
                        "CMS_GATEWAY_USER_URL=" + url(cinema)).run();
             var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()) {
            int port = ((ReactiveWebServerApplicationContext) context).getWebServer().getPort();
            var base = URI.create("http://127.0.0.1:" + port);
            assertEquals(38, GatewayRoutes.routes().size());

            var publicMovie = client.send(HttpRequest.newBuilder(base.resolve("/api/v1/movies"))
                    .timeout(Duration.ofSeconds(5)).header("X-Service-Token", "untrusted")
                    .header("X-Workflow-Budget-Ms", "3000").GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, publicMovie.statusCode());
            assertTrue(publicMovie.body().startsWith("cinema:null:null:"));
            String correlation = publicMovie.headers().firstValue("X-Correlation-ID").orElseThrow();
            assertEquals(List.of(correlation), publicMovie.headers().allValues("X-Correlation-ID"));
            assertTrue(publicMovie.body().endsWith(correlation));
            assertFalse(publicMovie.headers().firstValue("Set-Cookie").isPresent());

            var admin = "/api/v1/admin/showtimes/42/confirmed-orders";
            assertEquals(401, request(client, base, "GET", admin, null).statusCode());
            assertEquals(403, request(client, base, "GET", admin, token(signer, "CUSTOMER", 1800)).statusCode());
            var confirmed = request(client, base, "GET", admin, token(signer, "ADMIN", 1800));
            assertEquals(200, confirmed.statusCode());
            assertTrue(confirmed.body().startsWith("booking:"));
            assertEquals(1, confirmed.headers().allValues("X-Correlation-ID").size());
            var deleteGenre = request(client, base, "DELETE", "/api/v1/admin/genres/42", token(signer, "ADMIN", 1800));
            assertEquals(204, deleteGenre.statusCode());
            assertEquals(1, deleteGenre.headers().allValues("X-Correlation-ID").size());
            var unmapped = request(client, base, "POST", admin, token(signer, "ADMIN", 1800));
            assertEquals(404, unmapped.statusCode());
            assertEquals(1, unmapped.headers().allValues("X-Correlation-ID").size());

            var expired = request(client, base, "GET", "/api/v1/movies", token(signer, "CUSTOMER", -120));
            assertEquals(401, expired.statusCode());
            assertTrue(expired.body().contains("SYS_TOKEN_EXPIRED"));
            assertEquals(1, expired.headers().allValues("X-Correlation-ID").size());
            var invalid = request(client, base, "GET", "/api/v1/movies", "Bearer invalid");
            assertEquals(401, invalid.statusCode());
            assertTrue(invalid.body().contains("SYS_INVALID_TOKEN"));

            assertEquals(404, request(client, base, "GET", "/internal/v1/coordination-operations/42", null).statusCode());
            assertEquals(404, request(client, base, "GET", "/actuator/health", null).statusCode());
            assertEquals(404, request(client, base, "GET", "/api/v1/movies/", null).statusCode());
            assertEquals(404, request(client, base, "PUT", "/api/v1/users/me",
                    token(signer, "CUSTOMER", 1800)).statusCode());
        } finally {
            booking.stop(0);
            cinema.stop(0);
        }
    }

    private static HttpServer upstream(String name) throws Exception {
        var upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/", exchange -> {
            var headers = exchange.getRequestHeaders();
            String correlation = headers.getFirst("X-Correlation-ID");
            if (correlation != null) {
                exchange.getResponseHeaders().add("X-Correlation-ID", correlation);
            }
            if ("DELETE".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }
            byte[] content = (name + ":" + headers.getFirst("X-Service-Token") + ":"
                    + headers.getFirst("X-Workflow-Budget-Ms") + ":" + correlation)
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, content.length);
            try (var output = exchange.getResponseBody()) {
                output.write(content);
            }
        });
        upstream.start();
        return upstream;
    }

    private static String url(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static HttpResponse<String> request(HttpClient client, URI base, String method, String path, String bearer)
            throws Exception {
        var request = HttpRequest.newBuilder(base.resolve(path)).timeout(Duration.ofSeconds(5))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (bearer != null) {
            request.header("Authorization", bearer);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String token(NimbusJwtEncoder signer, String role, long expiresIn) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().subject("42").issuer("cms-user-service").audience(List.of("cms-api"))
                .issuedAt(now.minusSeconds(180)).expiresAt(now.plusSeconds(expiresIn))
                .id("fixture").claim("role", role).build();
        return "Bearer " + signer.encode(
                JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims)).getTokenValue();
    }
}
