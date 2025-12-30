package com.cloud.direct.upload.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "File upload request to generate presigned URL")
public class FileUploadRequest {

    @NotBlank(message = "File name is required")
    @Size(min = 1, max = 255, message = "File name must be between 1 and 255 characters")
    @Schema(description = "Original file name", example = "document.pdf")
    private String fileName;

    @NotBlank(message = "Content type is required")
    @Schema(description = "MIME type of the file", example = "application/pdf")
    private String contentType;

    @NotNull(message = "File size is required")
    @Positive(message = "File size must be positive")
    @Schema(description = "File size in bytes", example = "1048576")
    private Long fileSizeBytes;
}

