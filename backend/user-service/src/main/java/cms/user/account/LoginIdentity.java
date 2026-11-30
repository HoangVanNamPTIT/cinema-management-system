package cms.user.account;

public record LoginIdentity(Long userId, String email, String fullName, UserAccount.Role role) {
}
