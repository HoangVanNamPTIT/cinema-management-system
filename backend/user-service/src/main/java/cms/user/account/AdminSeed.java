package cms.user.account;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Component
class AdminSeed implements InitializingBean {
    private final UserAccountRepository accounts;
    private final TransactionTemplate transaction;
    private final RegistrationValidation validation;
    private final Environment environment;
    private final JsonMapper json;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);

    AdminSeed(UserAccountRepository accounts, PlatformTransactionManager manager,
              RegistrationValidation validation, Environment environment, JsonMapper json) {
        this.accounts = accounts;
        this.transaction = new TransactionTemplate(manager);
        this.validation = validation;
        this.environment = environment;
        this.json = json;
    }

    @Override
    public void afterPropertiesSet() {
        var input = json.createObjectNode()
                .put("email", environment.getRequiredProperty("CMS_USER_ADMIN_EMAIL"))
                .put("password", environment.getRequiredProperty("CMS_USER_ADMIN_PASSWORD"))
                .put("fullName", environment.getRequiredProperty("CMS_USER_ADMIN_FULL_NAME"));
        var settings = validation.validate(input)
                .orElseThrow(() -> new IllegalStateException("Invalid configured CMS administrator credentials"));
        try {
            transaction.executeWithoutResult(status -> {
                var account = accounts.findByEmail(settings.email());
                if (account.isPresent()) {
                    requireAdmin(account.orElseThrow());
                    return;
                }
                var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
                accounts.saveAndFlush(UserAccount.admin(settings.email(), encoder.encode(settings.password()),
                        settings.fullName(), now));
            });
        } catch (DataIntegrityViolationException failure) {
            if (!UserAccountRepository.duplicateEmail(failure)) {
                throw failure;
            }
            transaction.executeWithoutResult(status -> requireAdmin(accounts.findByEmail(settings.email())
                    .orElseThrow(() -> new IllegalStateException("CMS administrator seed conflict"))));
        }
    }

    private static void requireAdmin(UserAccount account) {
        if (account.role() != UserAccount.Role.ADMIN) {
            throw new IllegalStateException("Configured CMS administrator email belongs to a customer");
        }
    }
}
