package com.cloud.direct.upload.exception;

/**
 * Exception for unauthorized file upload attempts.
 */
public class UnauthorizedUploadException extends FileUploadException {
    public UnauthorizedUploadException(String message) {
        super(message, "UNAUTHORIZED_UPLOAD");
    }

    public UnauthorizedUploadException(String message, Throwable cause) {
        super(message, "UNAUTHORIZED_UPLOAD", cause);
    }
}

