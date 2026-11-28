package cms.cinema.web;

public final class CinemaRequestException extends RuntimeException {
    private final int status;
    private final String code;

    public CinemaRequestException(int status, String code) {
        super(code);
        this.status = status;
        this.code = code;
    }

    int status() {
        return status;
    }

    String code() {
        return code;
    }
}
