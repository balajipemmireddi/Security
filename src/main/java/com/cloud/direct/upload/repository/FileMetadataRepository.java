package com.cloud.direct.upload.repository;

import com.cloud.direct.upload.entity.FileMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileMetadataRepository extends JpaRepository<FileMetadata, String> {
    Optional<FileMetadata> findBySha256Hash(String hash);

    Optional<FileMetadata> findByS3Key(String s3Key);

    List<FileMetadata> findByUserIdOrderByCreatedAtDesc(String userId);

    List<FileMetadata> findByUploadStatus(String status);
}

