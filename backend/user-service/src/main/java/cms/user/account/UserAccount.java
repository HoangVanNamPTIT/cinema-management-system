package cms.user.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "users")
public class UserAccount {
    protected UserAccount() {
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    static UserAccount customer(String email, String passwordHash, String fullName, String phoneNumber,
                                Instant createdAt) {
        return create(email, passwordHash, fullName, phoneNumber, createdAt, Role.CUSTOMER);
    }

    static UserAccount admin(String email, String passwordHash, String fullName, Instant createdAt) {
        return create(email, passwordHash, fullName, null, createdAt, Role.ADMIN);
    }

    private static UserAccount create(String email, String passwordHash, String fullName, String phoneNumber,
                                      Instant createdAt, Role role) {
        var account = new UserAccount();
        account.email = email;
        account.passwordHash = passwordHash;
        account.fullName = fullName;
        account.phoneNumber = phoneNumber;
        account.role = role;
        account.createdAt = createdAt;
        account.updatedAt = createdAt;
        return account;
    }

    String phoneNumber() {
        return phoneNumber;
    }

    Instant createdAt() {
        return createdAt;
    }

    Instant updatedAt() {
        return updatedAt;
    }

    Long id() {
        return id;
    }

    String email() {
        return email;
    }

    String fullName() {
        return fullName;
    }

    String passwordHash() {
        return passwordHash;
    }

    Role role() {
        return role;
    }

    public enum Role {
        CUSTOMER,
        ADMIN
    }
}
