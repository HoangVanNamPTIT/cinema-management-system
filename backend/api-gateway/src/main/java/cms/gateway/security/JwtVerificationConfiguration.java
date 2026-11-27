package cms.gateway.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;

@Configuration(proxyBeanMethods = false)
class JwtVerificationConfiguration {
    @Bean
    ReactiveJwtDecoder userJwtDecoder(@Value("${CMS_JWT_PUBLIC_KEY_PATH}") String keyPath) {
        try (var input = Files.newInputStream(Path.of(keyPath))) {
            var key = RsaKeyConverters.x509().convert(input);
            if (key == null || key.getModulus().bitLength() < 2048) {
                throw new IllegalArgumentException("Expected RSA public key of at least 2048 bits");
            }
            var decoder = NimbusReactiveJwtDecoder.withPublicKey(key).signatureAlgorithm(SignatureAlgorithm.RS256).build();
            Duration skew = Duration.ofSeconds(30);
            var timestamp = new JwtTimestampValidator(skew);
            decoder.setJwtValidator(jwt -> {
                var claims = validateClaims(jwt);
                if (claims.hasErrors()) {
                    return claims;
                }
                if (jwt.getExpiresAt().isBefore(Instant.now().minus(skew))) {
                    return OAuth2TokenValidatorResult.failure(
                            new OAuth2Error("expired_token", "Expired CMS JWT", null));
                }
                return timestamp.validate(jwt);
            });
            return decoder;
        } catch (IOException | IllegalArgumentException failure) {
            throw new IllegalStateException("Unable to load the CMS JWT verification key");
        }
    }

    private static OAuth2TokenValidatorResult validateClaims(Jwt jwt) {
        String role = jwt.getClaimAsString("role");
        boolean valid = "cms-user-service".equals(jwt.getClaimAsString("iss"))
                && jwt.getAudience() != null && jwt.getAudience().contains("cms-api")
                && positiveCanonicalId(jwt.getSubject())
                && jwt.getIssuedAt() != null && jwt.getExpiresAt() != null
                && jwt.getId() != null && !jwt.getId().isBlank()
                && ("CUSTOMER".equals(role) || "ADMIN".equals(role));
        return valid ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid CMS JWT claims", null));
    }

    private static boolean positiveCanonicalId(String subject) {
        try {
            long id = Long.parseLong(subject);
            return id > 0 && Long.toString(id).equals(subject);
        } catch (NumberFormatException failure) {
            return false;
        }
    }
}
