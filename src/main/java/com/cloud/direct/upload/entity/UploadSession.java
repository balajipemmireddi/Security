package com.cloud.direct.upload.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * UploadSession entity tracking presigned URL sessions.
 * Used to prevent replay attacks and validate upload requests.
 */
@Entity
@Table(name = "upload_sessions", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_session_token", columnList = "session_token", unique = true),
    @Index(name = "idx_expiry_time", columnList = "expiry_time")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_metadata_id")
    private FileMetadata fileMetadata;

    @Column(nullable = false, length = 500, unique = true)
    private String sessionToken;

    @Column(nullable = false, length = 2000)
    private String presignedUrl;

    @Column(nullable = false)
    private LocalDateTime expiryTime;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isUsed = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isValid = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime usedAt;

    @Column(length = 500)
    private String invalidationReason;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

