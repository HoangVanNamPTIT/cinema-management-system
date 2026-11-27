package cms.user.account;

import cms.user.security.JwtTokenIssuer;
import cms.user.security.UserHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import java.io.IOException;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
class LoginController {
    private static final Set<String> FIELDS = Set.of("email", "password");
    private static final Pattern CORRELATION_ID = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    private final CredentialsAuthenticator authenticator;
    private final JwtTokenIssuer issuer;
    private final Validator validator;
    private final UserHttpProblems problems;
    private final JsonMapper json;

    LoginController(CredentialsAuthenticator authenticator, JwtTokenIssuer issuer, Validator validator,
                    UserHttpProblems problems, JsonMapper json) {
        this.authenticator = authenticator;
        this.issuer = issuer;
        this.validator = validator;
        this.problems = problems;
        this.json = json;
    }

    @PostMapping(path = "/api/v1/auth/login", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<LoginResponse> login(HttpServletRequest request, HttpServletResponse response) throws IOException {
        JsonNode input;
        try {
            input = json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(request.getInputStream());
        } catch (JacksonException failure) {
            problems.write(request, response, 400, "SYS_INVALID_REQUEST");
            return null;
        }
        if (input == null || input.isMissingNode()) {
            problems.write(request, response, 400, "SYS_INVALID_REQUEST");
            return null;
        }
        if (!input.isObject() || !FIELDS.equals(Set.copyOf(input.propertyNames()))
                || !input.get("email").isString() || !input.get("password").isString()) {
            problems.write(request, response, 400, "SYS_VALIDATION_FAILED");
            return null;
        }

        String address = input.get("email").asString().strip().toLowerCase(Locale.ROOT);
        if (address.isEmpty() || address.codePointCount(0, address.length()) > 254
                || !validator.validate(new LoginEmail(address)).isEmpty()) {
            problems.write(request, response, 400, "SYS_VALIDATION_FAILED");
            return null;
        }

        var authenticated = authenticator.authenticate(address, input.get("password").asString());
        if (authenticated.isEmpty()) {
            problems.write(request, response, 401, "US_INVALID_CREDENTIALS");
            return null;
        }

        var account = authenticated.orElseThrow();
        var token = issuer.issue(account);
        String correlationId = request.getHeader("X-Correlation-ID");
        if (correlationId == null || !CORRELATION_ID.matcher(correlationId).matches()) {
            correlationId = UUID.randomUUID().toString();
        }
        var user = new LoginUser(account.userId(), account.email(), account.fullName(), account.role());
        long expiresIn = Duration.between(token.getIssuedAt(), token.getExpiresAt()).toSeconds();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Correlation-ID", correlationId)
                .body(new LoginResponse(token.getTokenValue(), "Bearer", expiresIn, user));
    }

    private record LoginEmail(@Email String value) {
    }

    record LoginResponse(String accessToken, String tokenType, long expiresIn, LoginUser user) {
        @Override
        public String toString() {
            return "LoginResponse";
        }
    }

    record LoginUser(Long id, String email, String fullName, UserAccount.Role role) {
    }
}
