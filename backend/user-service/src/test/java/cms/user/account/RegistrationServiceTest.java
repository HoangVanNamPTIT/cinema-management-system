package cms.user.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class RegistrationServiceTest {
    @Test
    void insertsCustomerWithBcryptCostTenAndNoPasswordInResponse() {
        var accounts = mock(UserAccountRepository.class);
        String password = " fixture pass ";
        when(accounts.saveAndFlush(any())).thenAnswer(invocation -> {
            UserAccount account = invocation.getArgument(0);
            assertEquals(UserAccount.Role.CUSTOMER, account.role());
            assertTrue(account.passwordHash().matches("^\\$2[aby]\\$10\\$.*"));
            assertTrue(new BCryptPasswordEncoder(10).matches(password, account.passwordHash()));
            return account;
        });
        var result = new RegistrationService(accounts).register(new RegistrationValidation.Registration(
                "fixture@example.invalid", password, "Fixture", null));

        assertEquals(UserAccount.Role.CUSTOMER, result.role());
        assertFalse(result.toString().contains(password));
    }
}
