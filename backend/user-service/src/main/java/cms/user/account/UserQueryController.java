package cms.user.account;

import cms.user.security.UserHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UserQueryController {
    private final UserAccountRepository accounts;
    private final UserHttpProblems problems;

    UserQueryController(UserAccountRepository accounts, UserHttpProblems problems) {
        this.accounts = accounts;
        this.problems = problems;
    }

    @GetMapping("/api/v1/users/me")
    ResponseEntity<UserAccountView> profile(@AuthenticationPrincipal Jwt principal, HttpServletRequest request,
                                              HttpServletResponse response) throws IOException {
        var account = accounts.findById(Long.parseLong(principal.getSubject()));
        if (account.isEmpty()) {
            problems.write(request, response, 404, "US_USER_NOT_FOUND");
            return null;
        }
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request))
                .body(UserAccountView.from(account.orElseThrow()));
    }

    @GetMapping("/api/v1/admin/users")
    ResponseEntity<UserPage> users(@RequestParam(defaultValue = "0") String page,
                                    @RequestParam(defaultValue = "20") String size,
                                    @RequestParam(defaultValue = "id,asc") String sort,
                                    HttpServletRequest request, HttpServletResponse response) throws IOException {
        PageRequest paging;
        try {
            int number = Integer.parseInt(page);
            int limit = Integer.parseInt(size);
            Sort.Direction direction = switch (sort) {
                case "id,asc" -> Sort.Direction.ASC;
                case "id,desc" -> Sort.Direction.DESC;
                default -> throw new IllegalArgumentException("Unsupported user sort");
            };
            if (limit > 100) {
                throw new IllegalArgumentException("User page size exceeds the approved limit");
            }
            paging = PageRequest.of(number, limit, Sort.by(direction, "id"));
        } catch (IllegalArgumentException failure) {
            problems.write(request, response, 400, "SYS_VALIDATION_FAILED");
            return null;
        }
        var users = accounts.findAll(paging).map(AdminUser::from);
        return ResponseEntity.ok().header("X-Correlation-ID", problems.correlationId(request))
                .body(new UserPage(users.getContent(), users.getNumber(), users.getSize(),
                        users.getTotalElements(), users.getTotalPages()));
    }

    record UserPage(List<AdminUser> content, int page, int size, long totalElements, int totalPages) {
        @Override
        public String toString() {
            return "UserPage";
        }
    }

    record AdminUser(Long id, String email, String fullName, UserAccount.Role role, String createdAt) {
        static AdminUser from(UserAccount user) {
            return new AdminUser(user.id(), user.email(), user.fullName(), user.role(), user.createdAt().toString());
        }
    }
}
