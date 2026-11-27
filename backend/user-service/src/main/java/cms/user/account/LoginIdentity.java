package cms.user.account;

public record LoginIdentity(Long userId, UserAccount.Role role) {
}
