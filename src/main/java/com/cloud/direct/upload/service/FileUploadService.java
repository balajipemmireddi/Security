package com.cloud.direct.upload.service;

import com.cloud.direct.upload.dto.FileUploadRequest;
import com.cloud.direct.upload.dto.PresignedUrlResponse;
import com.cloud.direct.upload.entity.FileMetadata;
import com.cloud.direct.upload.entity.UploadSession;
import com.cloud.direct.upload.entity.User;
import com.cloud.direct.upload.exception.FileUploadException;
import com.cloud.direct.upload.exception.UnauthorizedUploadException;
import com.cloud.direct.upload.repository.FileMetadataRepository;
import com.cloud.direct.upload.repository.UploadSessionRepository;
import com.cloud.direct.upload.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Service for orchestrating file upload operations.
 * Handles presigned URL generation, session management, and upload completion.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class FileUploadService {

    private final S3Service s3Service;
    private final FileValidator fileValidator;
    private final FileMetadataRepository fileMetadataRepository;
    private final UploadSessionRepository uploadSessionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final IntegrityService integrityService;

    /**
     * Request presigned URL for file upload.
     * Validates file and generates short-lived upload session.
     */
    public PresignedUrlResponse requestUploadUrl(String userId, FileUploadRequest request) {
        log.info("Upload URL request from user: {}, fileName: {}", userId, request.getFileName());

        // Verify user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedUploadException("User not found"));

        if (!user.getIsActive()) {
            log.warn("Upload attempt by inactive user: {}", userId);
            throw new UnauthorizedUploadException("User account is inactive");
        }

        // Validate file
        fileValidator.validateFileUpload(
                request.getFileName(),
                request.getContentType(),
                request.getFileSizeBytes()
        );

        // Generate unique S3 key with user ID and timestamp
        String s3Key = generateS3Key(userId, request.getFileName());

        // Create presigned URL with expiry
        String presignedUrl = s3Service.generatePresignedUploadUrl(
                s3Key,
                request.getContentType(),
                request.getFileSizeBytes()
        );

        // Create file metadata record
        FileMetadata fileMetadata = FileMetadata.builder()
                .user(user)
                .originalFileName(request.getFileName())
                .s3Key(s3Key)
                .fileSizeBytes(request.getFileSizeBytes())
                .contentType(request.getContentType())
                .uploadStatus("PENDING")
                .sha256Hash("") // Will be set on completion
                .build();

        FileMetadata savedFileMetadata = fileMetadataRepository.save(fileMetadata);

        // Create upload session with unique token
        String sessionToken = UUID.randomUUID().toString();
        LocalDateTime expiryTime = LocalDateTime.now().plusMinutes(s3Service.getPresignedUrlExpiryMinutes());

        UploadSession uploadSession = UploadSession.builder()
                .user(user)
                .fileMetadata(savedFileMetadata)
                .sessionToken(sessionToken)
                .presignedUrl(presignedUrl)
                .expiryTime(expiryTime)
                .isUsed(false)
                .isValid(true)
                .build();

        uploadSessionRepository.save(uploadSession);

        log.info("Upload session created - sessionToken: {}, s3Key: {}, expiresIn: {} minutes",
                sessionToken, s3Key, s3Service.getPresignedUrlExpiryMinutes());

        auditService.logAudit(user, "UPLOAD_REQUEST", "SUCCESS",
                String.format("Upload URL requested for file: %s", request.getFileName()));

        return PresignedUrlResponse.builder()
                .presignedUrl(presignedUrl)
                .sessionToken(sessionToken)
                .s3Key(s3Key)
                .expiryTime(expiryTime)
                .expiresInSeconds((long) s3Service.getPresignedUrlExpiryMinutes() * 60)
                .uploadInstructions("Upload file to presigned URL using PUT request with Content-Type: " +
                        request.getContentType())
                .build();
    }

    /**
     * Complete file upload after successful S3 upload.
     * Verifies integrity and updates upload status.
     */
    public FileMetadata completeUpload(String userId, String sessionToken, String sha256Hash) {
        log.info("Upload completion request - sessionToken: {}, userId: {}", sessionToken, userId);

        // Verify user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedUploadException("User not found"));

        // Validate hash format
        if (!integrityService.isValidSha256Format(sha256Hash)) {
            log.warn("Invalid SHA-256 hash format: {}", sha256Hash);
            throw new FileUploadException("Invalid SHA-256 hash format", "INVALID_HASH_FORMAT");
        }

        // Verify session exists and is valid
        UploadSession uploadSession = uploadSessionRepository.findBySessionToken(sessionToken)
                .orElseThrow(() -> {
                    log.warn("Upload session not found: {}", sessionToken);
                    return new FileUploadException("Invalid upload session", "SESSION_NOT_FOUND");
                });

        // Check session ownership
        if (!uploadSession.getUser().getId().equals(userId)) {
            log.warn("Session ownership mismatch - sessionToken: {}, userId: {}", sessionToken, userId);
            throw new UnauthorizedUploadException("Session does not belong to user");
        }

        // Check session validity
        if (!uploadSession.getIsValid()) {
            log.warn("Upload session invalid: {}", sessionToken);
            throw new FileUploadException("Upload session is invalid", "INVALID_SESSION");
        }

        // Check session expiry
        if (LocalDateTime.now().isAfter(uploadSession.getExpiryTime())) {
            log.warn("Upload session expired: {}", sessionToken);
            uploadSession.setIsValid(false);
            uploadSession.setInvalidationReason("SESSION_EXPIRED");
            uploadSessionRepository.save(uploadSession);
            throw new FileUploadException("Upload session has expired", "SESSION_EXPIRED");
        }

        // Check if session already used
        if (uploadSession.getIsUsed()) {
            log.warn("Upload session already used (replay attack attempt): {}", sessionToken);
            throw new FileUploadException("Upload session already used", "REPLAY_ATTACK_DETECTED");
        }

        // Get file metadata
        FileMetadata fileMetadata = uploadSession.getFileMetadata();

        // Verify file exists in S3
        if (!s3Service.fileExists(fileMetadata.getS3Key())) {
            log.error("File not found in S3 after upload: {}", fileMetadata.getS3Key());
            fileMetadata.setUploadStatus("FAILED");
            fileMetadata.setUploadErrorMessage("File not found in S3");
            fileMetadataRepository.save(fileMetadata);
            throw new FileUploadException("File not found in S3", "FILE_NOT_FOUND_IN_S3");
        }

        // Update file metadata with hash and status
        fileMetadata.setSha256Hash(sha256Hash);
        fileMetadata.setUploadStatus("VERIFIED");
        fileMetadata.setCompletedAt(LocalDateTime.now());
        fileMetadataRepository.save(fileMetadata);

        // Mark session as used
        uploadSession.setIsUsed(true);
        uploadSession.setUsedAt(LocalDateTime.now());
        uploadSessionRepository.save(uploadSession);

        log.info("Upload completed successfully - fileId: {}, s3Key: {}, hash: {}",
                fileMetadata.getId(), fileMetadata.getS3Key(), sha256Hash);

        auditService.logAudit(user, "UPLOAD_COMPLETE", "SUCCESS",
                String.format("File uploaded: %s (hash: %s)", fileMetadata.getOriginalFileName(), sha256Hash));

        return fileMetadata;
    }

    /**
     * Generate unique S3 object key with user ID and timestamp.
     * Format: uploads/{userId}/{timestamp}/{originalFileName}
     */
    private String generateS3Key(String userId, String originalFileName) {
        String timestamp = System.currentTimeMillis() + "";
        return String.format("uploads/%s/%s/%s", userId, timestamp, sanitizeFileName(originalFileName));
    }

    /**
     * Sanitize file name to prevent issues in S3 keys.
     */
    private String sanitizeFileName(String fileName) {
        // Remove special characters but keep dots and dashes
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    /**
     * Get upload history for user.
     */
    @Transactional(readOnly = true)
    public java.util.List<FileMetadata> getUserUploadHistory(String userId) {
        return fileMetadataRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}

