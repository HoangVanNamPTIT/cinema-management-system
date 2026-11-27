package cms.user.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class CredentialsAuthenticatorTest {
    private final UserAccountRepository accounts = mock(UserAccountRepository.class);
    private final CredentialsAuthenticator authenticator = new CredentialsAuthenticator(accounts);

    @Test
    void normalizesEmailWithoutChangingPassword() {
        var user = mock(UserAccount.class);
        when(user.id()).thenReturn(42L);
        when(user.email()).thenReturn("name+film@example.invalid");
        when(user.fullName()).thenReturn("Fixture");
        when(user.role()).thenReturn(UserAccount.Role.CUSTOMER);
        when(user.passwordHash()).thenReturn(new BCryptPasswordEncoder(10).encode(" exact input "));
        when(accounts.findByEmail("name+film@example.invalid")).thenReturn(Optional.of(user));

        assertEquals(Optional.of(new LoginIdentity(42L, "name+film@example.invalid", "Fixture", UserAccount.Role.CUSTOMER)),
                authenticator.authenticate(" NAME+FILM@EXAMPLE.INVALID ", " exact input "));
        assertTrue(authenticator.authenticate("name+film@example.invalid", "exact input").isEmpty());
    }

    @Test
    void missingAccountAndUnrepresentablePasswordFailWithoutTruncation() {
        assertTrue(authenticator.authenticate("missing@example.invalid", "wrong").isEmpty());
        verify(accounts).findByEmail("missing@example.invalid");
        assertTrue(authenticator.authenticate("missing@example.invalid", "á".repeat(37)).isEmpty());
    }
}
