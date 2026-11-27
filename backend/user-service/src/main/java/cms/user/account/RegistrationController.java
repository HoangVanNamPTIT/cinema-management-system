package cms.user.account;

import cms.user.security.UserHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@RestController
class RegistrationController {
    private final RegistrationValidation validation;
    private final RegistrationService registration;
    private final UserHttpProblems problems;
    private final JsonMapper json;

    RegistrationController(RegistrationValidation validation, RegistrationService registration,
                           UserHttpProblems problems, JsonMapper json) {
        this.validation = validation;
        this.registration = registration;
        this.problems = problems;
        this.json = json;
    }

    @PostMapping(path = "/api/v1/auth/register", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<UserAccountView> register(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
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
        var prepared = validation.validate(input);
        if (prepared.isEmpty()) {
            problems.write(request, response, 400, "SYS_VALIDATION_FAILED");
            return null;
        }
        try {
            var account = registration.register(prepared.orElseThrow());
            return ResponseEntity.status(HttpStatus.CREATED)
                    .header("X-Correlation-ID", problems.correlationId(request)).body(account);
        } catch (DataIntegrityViolationException failure) {
            if (!duplicateEmail(failure)) {
                throw failure;
            }
            problems.write(request, response, 409, "US_EMAIL_ALREADY_EXISTS");
            return null;
        }
    }

    private static boolean duplicateEmail(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && sql.getErrorCode() == 1062
                    && sql.getMessage() != null && sql.getMessage().contains("uq_users_email")) {
                return true;
            }
        }
        return false;
    }
}
