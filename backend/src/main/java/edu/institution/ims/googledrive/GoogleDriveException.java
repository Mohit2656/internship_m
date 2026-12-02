package edu.institution.ims.googledrive;

import org.springframework.http.HttpStatus;

public class GoogleDriveException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final boolean retryable;

    public GoogleDriveException(HttpStatus status, String code, String message) {
        this(status, code, message, false);
    }

    public GoogleDriveException(HttpStatus status, String code, String message, boolean retryable) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public boolean isRetryable() { return retryable; }
}
