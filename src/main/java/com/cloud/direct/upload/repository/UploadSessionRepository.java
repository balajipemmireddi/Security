package com.cloud.direct.upload.repository;

import com.cloud.direct.upload.entity.UploadSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UploadSessionRepository extends JpaRepository<UploadSession, String> {
    Optional<UploadSession> findBySessionToken(String sessionToken);

    List<UploadSession> findByExpiryTimeBeforeAndIsValidTrue(LocalDateTime expiryTime);

    List<UploadSession> findByUserIdOrderByCreatedAtDesc(String userId);
}

