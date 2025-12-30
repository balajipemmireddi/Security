package com.cloud.direct.upload.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "File metadata response after successful upload")
public class FileMetadataResponse {

    @Schema(description = "File metadata ID", example = "550e8400-e29b-41d4-a716-446655440000")
    private String id;

    @Schema(description = "Original file name", example = "document.pdf")
    private String originalFileName;

    @Schema(description = "S3 object key", example = "uploads/user123/1702572000000/document.pdf")
    private String s3Key;

    @Schema(description = "File size in bytes", example = "1048576")
    private Long fileSizeBytes;

    @Schema(description = "MIME type", example = "application/pdf")
    private String contentType;

    @Schema(description = "SHA-256 hash", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    private String sha256Hash;

    @Schema(description = "Upload status", example = "VERIFIED")
    private String uploadStatus;

    @Schema(description = "Upload completion time")
    private LocalDateTime completedAt;
}

