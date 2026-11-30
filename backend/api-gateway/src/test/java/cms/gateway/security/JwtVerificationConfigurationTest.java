package cms.gateway.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class JwtVerificationConfigurationTest {
    @TempDir
    Path temp;

    @Test
    void verifiesRealRs256TokenAndRejectsInvalidClaims() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        var key = new RSAKey.Builder((RSAPublicKey) pair.getPublic()).privateKey(pair.getPrivate()).build();
        var signer = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        var pem = Files.writeString(temp.resolve("public.pem"), "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(pair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n");
        var decoder = new JwtVerificationConfiguration().userJwtDecoder(pem.toString());

        var valid = token(signer, "cms-user-service", "cms-api", "42", Instant.now().minusSeconds(10));
        assertEquals("42", decoder.decode(valid).block().getSubject());
        for (String invalid : List.of(
                token(signer, "other", "cms-api", "42", Instant.now().plusSeconds(120)),
                token(signer, "cms-user-service", "other", "42", Instant.now().plusSeconds(120)),
                token(signer, "cms-user-service", "cms-api", "0", Instant.now().plusSeconds(120)),
                token(signer, "cms-user-service", "cms-api", "42", Instant.now().minusSeconds(120)))) {
            assertThrows(JwtException.class, () -> decoder.decode(invalid).block());
        }
    }

    private static String token(NimbusJwtEncoder signer, String issuer, String audience, String id, Instant expiry) {
        var claims = JwtClaimsSet.builder().subject(id).issuer(issuer).audience(List.of(audience))
                .issuedAt(Instant.now().minusSeconds(240)).expiresAt(expiry).id("fixture")
                .claim("role", "CUSTOMER").build();
        return signer.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
                .getTokenValue();
    }
}
