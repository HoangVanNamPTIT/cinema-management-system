package cms.user.account;

import cms.user.security.UserHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class UserApiRequestErrors {
    private final UserHttpProblems problems;

    UserApiRequestErrors(UserHttpProblems problems) {
        this.problems = problems;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    void invalidRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupportedMediaType(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }
}
