package cms.user.account;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class RegistrationService {
    private final UserAccountRepository accounts;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    RegistrationService(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public UserAccountView register(RegistrationValidation.Registration registration) {
        var account = UserAccount.customer(registration.email(), encoder.encode(registration.password()),
                registration.fullName(), registration.phoneNumber(), Instant.now().truncatedTo(ChronoUnit.MICROS));
        return UserAccountView.from(accounts.saveAndFlush(account));
    }
}
