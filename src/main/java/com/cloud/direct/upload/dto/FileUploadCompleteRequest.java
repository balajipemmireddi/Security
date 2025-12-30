package com.cloud.direct.upload.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "File upload completion callback with integrity verification")
public class FileUploadCompleteRequest {

    @NotBlank(message = "Session token is required")
    @Schema(description = "Session token from presigned URL response", example = "550e8400-e29b-41d4-a716-446655440000")
    private String sessionToken;

    @NotBlank(message = "SHA-256 hash is required")
    @Size(min = 64, max = 64, message = "SHA-256 hash must be exactly 64 hexadecimal characters")
    @Schema(description = "SHA-256 hash of the uploaded file (hex encoded)", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    private String sha256Hash;
}

