package cms.user.account;

import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
class RegistrationValidation {
    private static final Set<String> FIELDS = Set.of("email", "password", "fullName", "phoneNumber");
    private final Validator validator;

    RegistrationValidation(Validator validator) {
        this.validator = validator;
    }

    Optional<Registration> validate(JsonNode input) {
        if (!input.isObject() || !FIELDS.containsAll(input.propertyNames())
                || !input.path("email").isString() || !input.path("password").isString()
                || !input.path("fullName").isString()) {
            return Optional.empty();
        }
        JsonNode phone = input.path("phoneNumber");
        if (!phone.isMissingNode() && !phone.isNull() && !phone.isString()) {
            return Optional.empty();
        }

        String email = input.path("email").asString().strip().toLowerCase(Locale.ROOT);
        String name = input.path("fullName").asString();
        String password = input.path("password").asString();
        String phoneNumber = phone.isString() ? phone.asString() : null;
        if (email.isEmpty() || characters(email) > 254 || !validator.validate(new EmailAddress(email)).isEmpty()
                || name.isBlank() || characters(name) > 150
                || characters(password) < 8 || password.length() > 72
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || (phoneNumber != null && characters(phoneNumber) > 20)) {
            return Optional.empty();
        }
        return Optional.of(new Registration(email, password, name, phoneNumber));
    }

    private static int characters(String value) {
        return value.codePointCount(0, value.length());
    }

    private record EmailAddress(@Email String value) {
    }

    record Registration(String email, String password, String fullName, String phoneNumber) {
        @Override
        public String toString() {
            return "Registration";
        }
    }
}
