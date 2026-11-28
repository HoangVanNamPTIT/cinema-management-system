package cms.cinema.web;

import cms.cinema.security.CinemaHttpProblems;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class CinemaControllerAdvice {
    private final CinemaHttpProblems problems;

    CinemaControllerAdvice(CinemaHttpProblems problems) {
        this.problems = problems;
    }

    @ExceptionHandler(CinemaRequestException.class)
    void rejected(CinemaRequestException failure, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        problems.write(request, response, failure.status(), failure.code());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    void invalidRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 400, "SYS_INVALID_REQUEST");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    void unsupportedMedia(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 415, "SYS_UNSUPPORTED_MEDIA_TYPE");
    }

    @ExceptionHandler(DataAccessException.class)
    void databaseFailure(HttpServletRequest request, HttpServletResponse response) throws IOException {
        problems.write(request, response, 500, "SYS_INTERNAL_ERROR");
    }
}
