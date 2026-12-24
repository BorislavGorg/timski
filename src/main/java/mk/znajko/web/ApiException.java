package mk.znajko.web;

import org.springframework.http.HttpStatus;

/**
 * Грешка со порака што може да се прикаже на корисникот. Пораката е клуч од i18n/messages*.properties,
 * а {@link GlobalExceptionHandler} ја преведува на јазикот на корисникот.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String messageKey) {
        super(messageKey);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessageKey() {
        return getMessage();
    }

    public static ApiException notFound(String messageKey) {
        return new ApiException(HttpStatus.NOT_FOUND, messageKey);
    }

    public static ApiException badRequest(String messageKey) {
        return new ApiException(HttpStatus.BAD_REQUEST, messageKey);
    }

    public static ApiException forbidden(String messageKey) {
        return new ApiException(HttpStatus.FORBIDDEN, messageKey);
    }

    public static ApiException conflict(String messageKey) {
        return new ApiException(HttpStatus.CONFLICT, messageKey);
    }
}
