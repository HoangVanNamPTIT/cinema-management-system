package cms.user.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cms.user.account.LoginIdentity;
import cms.user.account.UserAccount;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class JwtTokenIssuerTest {
    @TempDir
    Path directory;

    @Test
    void signsApprovedClaimsWithAnActualRsaKey() throws Exception {
        var pair = rsa(2048);
        var now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        var issuer = JwtSigningConfiguration.fromPkcs8(write(pair), Clock.fixed(now, ZoneOffset.UTC));
        var account = new LoginIdentity(Long.MAX_VALUE, "fixture@example.invalid", "Fixture", UserAccount.Role.ADMIN);
        var issued = issuer.issue(account);
        var verified = NimbusJwtDecoder.withPublicKey((RSAPublicKey) pair.getPublic()).build()
                .decode(issued.getTokenValue());

        assertEquals("RS256", verified.getHeaders().get("alg"));
        assertEquals("9223372036854775807", verified.getSubject());
        assertEquals("cms-user-service", verified.getClaimAsString("iss"));
        assertEquals(List.of("cms-api"), verified.getAudience());
        assertEquals("ADMIN", verified.getClaimAsString("role"));
        assertEquals(now, verified.getIssuedAt());
        assertEquals(now.plus(Duration.ofMinutes(30)), verified.getExpiresAt());
        assertNotEquals(verified.getId(), issuer.issue(account).getId());

        var otherPublicKey = (RSAPublicKey) rsa(2048).getPublic();
        assertThrows(JwtException.class,
                () -> NimbusJwtDecoder.withPublicKey(otherPublicKey).build().decode(issued.getTokenValue()));
    }

    @Test
    void refusesMissingAndUndersizedKeys() throws Exception {
        assertThrows(IllegalStateException.class,
                () -> JwtSigningConfiguration.fromPkcs8(directory.resolve("absent.pem"), Clock.systemUTC()));
        var shortKey = write(rsa(1024));
        assertThrows(IllegalStateException.class,
                () -> JwtSigningConfiguration.fromPkcs8(shortKey, Clock.systemUTC()));
    }

    private Path write(KeyPair pair) throws IOException {
        return Files.writeString(directory.resolve("fixture.pem"), "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(pair.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n");
    }

    private static KeyPair rsa(int bits) throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(bits);
        return generator.generateKeyPair();
    }
}
