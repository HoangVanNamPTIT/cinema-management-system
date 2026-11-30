package cms.user.account;

record UserAccountView(Long id, String email, String fullName, UserAccount.Role role, String phoneNumber,
                       String createdAt, String updatedAt) {
    static UserAccountView from(UserAccount user) {
        return new UserAccountView(user.id(), user.email(), user.fullName(), user.role(), user.phoneNumber(),
                user.createdAt().toString(), user.updatedAt().toString());
    }

    @Override
    public String toString() {
        return "UserAccountView";
    }
}
