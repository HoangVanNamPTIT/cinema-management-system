package cms.user.security;

import cms.user.account.LoginIdentity;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

public final class JwtTokenIssuer {
    private static final String ISSUER = "cms-user-service";
    private static final String AUDIENCE = "cms-api";
    private static final Duration LIFETIME = Duration.ofMinutes(30);

    private final JwtEncoder encoder;
    private final Clock clock;

    JwtTokenIssuer(JwtEncoder encoder, Clock clock) {
        this.encoder = encoder;
        this.clock = clock;
    }

    public Jwt issue(LoginIdentity account) {
        var now = clock.instant();
        var claims = JwtClaimsSet.builder()
                .subject(Long.toString(account.userId()))
                .issuer(ISSUER)
                .audience(List.of(AUDIENCE))
                .issuedAt(now)
                .expiresAt(now.plus(LIFETIME))
                .id(UUID.randomUUID().toString())
                .claim("role", account.role().name())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims));
    }
}
