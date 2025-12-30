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
@Schema(description = "Presigned URL response for direct S3 upload")
public class PresignedUrlResponse {

    @Schema(description = "Presigned URL for direct S3 upload", example = "https://s3.amazonaws.com/bucket/...")
    private String presignedUrl;

    @Schema(description = "Session token for upload verification", example = "550e8400-e29b-41d4-a716-446655440000")
    private String sessionToken;

    @Schema(description = "S3 object key", example = "uploads/user123/1702572000000/document.pdf")
    private String s3Key;

    @Schema(description = "URL expiration time")
    private LocalDateTime expiryTime;

    @Schema(description = "Expiration time in seconds from now")
    private Long expiresInSeconds;

    @Schema(description = "Instructions for upload")
    private String uploadInstructions;
}

