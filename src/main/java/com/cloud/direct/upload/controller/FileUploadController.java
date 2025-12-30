package com.cloud.direct.upload.controller;

import com.cloud.direct.upload.dto.FileUploadRequest;
import com.cloud.direct.upload.dto.FileUploadCompleteRequest;
import com.cloud.direct.upload.dto.PresignedUrlResponse;
import com.cloud.direct.upload.dto.FileMetadataResponse;
import com.cloud.direct.upload.entity.FileMetadata;
import com.cloud.direct.upload.service.FileUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for file upload operations.
 * Handles presigned URL requests and upload completion.
 */
@Slf4j
@RestController
@RequestMapping("/uploads")
@RequiredArgsConstructor
@Tag(name = "File Upload", description = "Secure file upload endpoints with direct S3 integration")
@SecurityRequirement(name = "bearerAuth")
public class FileUploadController {

    private final FileUploadService fileUploadService;

    /**
     * Request presigned URL for direct S3 upload.
     */
    @PostMapping("/request")
    @Operation(
            summary = "Request presigned upload URL",
            description = "Generate a presigned URL for direct file upload to S3"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Presigned URL generated successfully",
            content = @Content(schema = @Schema(implementation = PresignedUrlResponse.class))
    )
    @ApiResponse(responseCode = "400", description = "Invalid file parameters")
    @ApiResponse(responseCode = "401", description = "Unauthorized")
    public ResponseEntity<PresignedUrlResponse> requestUploadUrl(
            @Valid @RequestBody FileUploadRequest request,
            Authentication authentication) {

        String userId = authentication.getName();
        log.info("Upload URL request from user: {}, file: {}", userId, request.getFileName());

        try {
            PresignedUrlResponse response = fileUploadService.requestUploadUrl(userId, request);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Error generating presigned URL", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Complete file upload and verify integrity.
     */
    @PostMapping("/complete")
    @Operation(
            summary = "Complete file upload",
            description = "Finalize upload and verify file integrity with SHA-256 hash"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Upload completed successfully",
            content = @Content(schema = @Schema(implementation = FileMetadataResponse.class))
    )
    @ApiResponse(responseCode = "400", description = "Invalid session or hash mismatch")
    @ApiResponse(responseCode = "401", description = "Unauthorized")
    public ResponseEntity<FileMetadataResponse> completeUpload(
            @Valid @RequestBody FileUploadCompleteRequest request,
            Authentication authentication) {

        String userId = authentication.getName();
        log.info("Upload completion request from user: {}, sessionToken: {}", userId, request.getSessionToken());

        try {
            FileMetadata fileMetadata = fileUploadService.completeUpload(
                    userId,
                    request.getSessionToken(),
                    request.getSha256Hash()
            );

            FileMetadataResponse response = mapToResponse(fileMetadata);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            log.error("Error completing upload", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get upload history for authenticated user.
     */
    @GetMapping("/history")
    @Operation(
            summary = "Get upload history",
            description = "Retrieve list of all files uploaded by the authenticated user"
    )
    @ApiResponse(
            responseCode = "200",
            description = "Upload history retrieved successfully"
    )
    @ApiResponse(responseCode = "401", description = "Unauthorized")
    public ResponseEntity<List<FileMetadataResponse>> getUploadHistory(Authentication authentication) {
        String userId = authentication.getName();
        log.info("Upload history request from user: {}", userId);

        List<FileMetadata> files = fileUploadService.getUserUploadHistory(userId);
        List<FileMetadataResponse> responses = files.stream()
                .map(this::mapToResponse)
                .toList();

        return ResponseEntity.ok(responses);
    }

    /**
     * Map FileMetadata entity to DTO.
     */
    private FileMetadataResponse mapToResponse(FileMetadata fileMetadata) {
        return FileMetadataResponse.builder()
                .id(fileMetadata.getId())
                .originalFileName(fileMetadata.getOriginalFileName())
                .s3Key(fileMetadata.getS3Key())
                .fileSizeBytes(fileMetadata.getFileSizeBytes())
                .contentType(fileMetadata.getContentType())
                .sha256Hash(fileMetadata.getSha256Hash())
                .uploadStatus(fileMetadata.getUploadStatus())
                .completedAt(fileMetadata.getCompletedAt())
                .build();
    }
}

