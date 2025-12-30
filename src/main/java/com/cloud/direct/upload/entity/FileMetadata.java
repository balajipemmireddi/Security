package com.cloud.direct.upload.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * FileMetadata entity storing information about uploaded files.
 * Tracks file location, hash, size, and upload status.
 */
@Entity
@Table(name = "file_metadata", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_s3_key", columnList = "s3_key"),
    @Index(name = "idx_sha256_hash", columnList = "sha256_hash"),
    @Index(name = "idx_upload_status", columnList = "upload_status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 500)
    private String originalFileName;

    @Column(nullable = false, length = 500)
    private String s3Key;

    @Column(nullable = false)
    private Long fileSizeBytes;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false, length = 64)
    private String sha256Hash;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String uploadStatus = "PENDING"; // PENDING, COMPLETED, FAILED, VERIFIED

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime completedAt;

    @Column
    private String uploadErrorMessage;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

