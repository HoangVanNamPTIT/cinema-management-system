package cms.user.account;

import cms.user.security.UserHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class UserApiRequestErrors {
    private final UserHttpProblems problems;

    UserApiRequestErrors(UserHttpProblems problems) {
        this.problems = problems;
    }

    @ExceptionHandler(DataAccessException.class)
    void persistenceFailure(HttpServletRequest request, HttpServletResponse response) throws IOException {
        LoggerFactory.getLogger(UserApiRequestErrors.class).warn("User persistence operation failed");
        problems.write(request, response, 500, "SYS_INTERNAL_ERROR");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupportedMediaType(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }
}
