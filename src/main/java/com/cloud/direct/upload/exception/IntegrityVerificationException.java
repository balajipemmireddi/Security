package com.cloud.direct.upload.exception;

/**
 * Exception for file integrity verification failures.
 */
public class IntegrityVerificationException extends FileUploadException {
    public IntegrityVerificationException(String message) {
        super(message, "INTEGRITY_VERIFICATION_FAILED");
    }

    public IntegrityVerificationException(String message, Throwable cause) {
        super(message, "INTEGRITY_VERIFICATION_FAILED", cause);
    }
}

