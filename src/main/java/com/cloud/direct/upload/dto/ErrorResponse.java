package com.cloud.direct.upload.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Generic error response")
public class ErrorResponse {

    @Schema(description = "Error code", example = "INVALID_FILE_SIZE")
    private String errorCode;

    @Schema(description = "Error message", example = "File size exceeds maximum allowed")
    private String message;

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Timestamp of error")
    private String timestamp;

    @Schema(description = "Request path that caused error")
    private String path;
}

