package cms.user.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class RegistrationValidationTest {
    @Test
    void preservesPasswordAndEnforcesUnicodeAndWireConstraints() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = new RegistrationValidation(factory.getValidator());
            var json = JsonMapper.builder().build();
            var input = json.createObjectNode().put("email", " Name+CMS@EXAMPLE.INVALID ")
                    .put("password", " secret ").put("fullName", "🎬".repeat(150)).putNull("phoneNumber");
            var valid = validator.validate(input).orElseThrow();
            assertEquals("name+cms@example.invalid", valid.email());
            assertEquals(" secret ", valid.password());
            assertFalse(valid.toString().contains(valid.password()));

            input.put("fullName", "🎬".repeat(151));
            assertTrue(validator.validate(input).isEmpty());
            input.put("fullName", "Fixture").put("password", "á".repeat(36));
            assertTrue(validator.validate(input).isPresent());
            input.put("password", "á".repeat(37));
            assertTrue(validator.validate(input).isEmpty());
            input.put("password", "valid-123").put("role", "ADMIN");
            assertTrue(validator.validate(input).isEmpty());
        }
    }
}
