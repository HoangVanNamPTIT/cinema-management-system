package cms.user.security;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.Clock;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration(proxyBeanMethods = false)
class JwtSigningConfiguration {
    @Bean
    JwtTokenIssuer jwtTokenIssuer(@Value("${CMS_USER_JWT_PRIVATE_KEY_PATH}") String keyPath) {
        return fromPkcs8(Path.of(keyPath), Clock.systemUTC());
    }

    static JwtTokenIssuer fromPkcs8(Path keyPath, Clock clock) {
        try {
            String pem = Files.readString(keyPath).strip();
            String start = "-----BEGIN PRIVATE KEY-----";
            String end = "-----END PRIVATE KEY-----";
            if (!pem.startsWith(start) || !pem.endsWith(end)) {
                throw new IllegalArgumentException("Expected PKCS#8 PEM");
            }

            byte[] der = Base64.getDecoder()
                    .decode(pem.substring(start.length(), pem.length() - end.length()).replaceAll("\\s+", ""));
            var factory = KeyFactory.getInstance("RSA");
            if (!(factory.generatePrivate(new PKCS8EncodedKeySpec(der)) instanceof RSAPrivateCrtKey privateKey)
                    || privateKey.getModulus().bitLength() < 2048) {
                throw new IllegalArgumentException("Expected RSA key of at least 2048 bits");
            }

            var publicKey = (RSAPublicKey) factory.generatePublic(
                    new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
            var signingKey = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
            return new JwtTokenIssuer(new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(signingKey))), clock);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException failure) {
            throw new IllegalStateException("Unable to load the User Service JWT signing key");
        }
    }
}
