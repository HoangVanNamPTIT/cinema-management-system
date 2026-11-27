package cms.user.account;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CredentialsAuthenticator {
    private final UserAccountRepository accounts;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);
    private final String missingAccountHash = encoder.encode("missing-account-verification");

    CredentialsAuthenticator(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public Optional<LoginIdentity> authenticate(String email, String password) {
        if (email == null || password == null || password.length() > 72
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return Optional.empty();
        }
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (normalizedEmail.isEmpty() || normalizedEmail.codePointCount(0, normalizedEmail.length()) > 254) {
            return Optional.empty();
        }
        var account = accounts.findByEmail(normalizedEmail);
        String hash = account.map(UserAccount::passwordHash).orElse(missingAccountHash);
        if (!encoder.matches(password, hash)) {
            return Optional.empty();
        }
        return account.map(user -> new LoginIdentity(user.id(), user.email(), user.fullName(), user.role()));
    }
}
