package com.cloud.direct.upload.service;

import com.cloud.direct.upload.exception.FileUploadException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Service for file validation including MIME type, size, and filename checks.
 * Prevents malicious file uploads and enforces security policies.
 */
@Slf4j
@Service
public class FileValidator {

    @Value("${app.upload.allowed-mime-types}")
    private String allowedMimeTypes;

    @Value("${app.upload.max-file-size-bytes}")
    private long maxFileSizeBytes;

    @Value("${app.upload.allowed-extensions}")
    private String allowedExtensions;

    /**
     * Validate file upload request comprehensively.
     */
    public void validateFileUpload(String fileName, String contentType, long fileSizeBytes) {
        validateFileName(fileName);
        validateContentType(contentType);
        validateFileSize(fileSizeBytes);
    }

    /**
     * Validate file name for security issues.
     * Prevents path traversal and other filename-based attacks.
     */
    private void validateFileName(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new FileUploadException("File name cannot be empty", "INVALID_FILE_NAME");
        }

        // Remove path separators to prevent directory traversal
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            log.warn("Security: Path traversal attempt detected in filename: {}", fileName);
            throw new FileUploadException("Invalid file name: path traversal detected", "INVALID_FILE_NAME");
        }

        if (fileName.length() > 255) {
            throw new FileUploadException("File name is too long (max 255 characters)", "INVALID_FILE_NAME");
        }

        // Validate extension
        String extension = getFileExtension(fileName);
        if (!isAllowedExtension(extension)) {
            log.warn("Security: File with disallowed extension uploaded: {}", extension);
            throw new FileUploadException("File type not allowed: " + extension, "DISALLOWED_FILE_TYPE");
        }
    }

    /**
     * Validate MIME type against whitelist.
     */
    private void validateContentType(String contentType) {
        if (contentType == null || contentType.trim().isEmpty()) {
            throw new FileUploadException("Content type is required", "MISSING_CONTENT_TYPE");
        }

        Set<String> allowedTypes = new HashSet<>(Arrays.asList(allowedMimeTypes.split(",")));
        if (!allowedTypes.contains(contentType.trim())) {
            log.warn("Security: Disallowed MIME type upload attempt: {}", contentType);
            throw new FileUploadException("MIME type not allowed: " + contentType, "DISALLOWED_MIME_TYPE");
        }
    }

    /**
     * Validate file size against maximum allowed.
     */
    private void validateFileSize(long fileSizeBytes) {
        if (fileSizeBytes <= 0) {
            throw new FileUploadException("File size must be positive", "INVALID_FILE_SIZE");
        }

        if (fileSizeBytes > maxFileSizeBytes) {
            throw new FileUploadException(
                    String.format("File size exceeds maximum allowed (%d bytes)", maxFileSizeBytes),
                    "FILE_SIZE_EXCEEDED"
            );
        }
    }

    /**
     * Extract file extension from filename.
     */
    private String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex <= 0 || lastDotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDotIndex + 1).toLowerCase();
    }

    /**
     * Check if file extension is in whitelist.
     */
    private boolean isAllowedExtension(String extension) {
        Set<String> allowed = new HashSet<>(Arrays.asList(allowedExtensions.split(",")));
        return allowed.contains(extension);
    }

    /**
     * Get maximum allowed file size in bytes.
     */
    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    /**
     * Check if MIME type is allowed.
     */
    public boolean isMimeTypeAllowed(String contentType) {
        Set<String> allowedTypes = new HashSet<>(Arrays.asList(allowedMimeTypes.split(",")));
        return allowedTypes.contains(contentType);
    }
}

