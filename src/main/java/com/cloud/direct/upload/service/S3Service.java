package com.cloud.direct.upload.service;

import com.cloud.direct.upload.exception.FileUploadException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import jakarta.annotation.PostConstruct;
import java.net.URI;
import java.time.Duration;

/**
 * Service for AWS S3 integration.
 * Handles presigned URL generation, file verification, and S3 operations.
 */
@Slf4j
@Service
public class S3Service {

    @Value("${aws.s3.region}")
    private String region;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.s3.access-key}")
    private String accessKey;

    @Value("${aws.s3.secret-key}")
    private String secretKey;

    @Value("${aws.s3.endpoint:#{null}}")
    private String endpoint;

    @Value("${aws.s3.presigned-url-expiry-minutes:5}")
    private int presignedUrlExpiryMinutes;

    @Value("${aws.s3.require-encryption:false}")
    private boolean requireEncryption;

    private S3Client s3Client;
    private S3Presigner presigner;

    /**
     * Initialize S3 client with configured credentials and region.
     */
    @PostConstruct
    public void initializeS3Client() {
        try {
            S3ClientBuilder builder = S3Client.builder()
                    .region(Region.of(region));

            // Use provided credentials if available
            if (accessKey != null && !accessKey.isEmpty() && secretKey != null && !secretKey.isEmpty()) {
                AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);
                builder.credentialsProvider(StaticCredentialsProvider.create(credentials));
            }

            // Use custom endpoint if provided (for LocalStack)
            if (endpoint != null && !endpoint.isEmpty()) {
                builder.endpointOverride(URI.create(endpoint));
                log.info("Using custom S3 endpoint: {}", endpoint);
            }

            s3Client = builder.build();

            // Initialize presigner with same configuration
            S3Presigner.Builder presignerBuilder = S3Presigner.builder()
                    .region(Region.of(region));

            if (endpoint != null && !endpoint.isEmpty()) {
                presignerBuilder.endpointOverride(URI.create(endpoint));
            }

            if (accessKey != null && !accessKey.isEmpty() && secretKey != null && !secretKey.isEmpty()) {
                AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);
                presignerBuilder.credentialsProvider(StaticCredentialsProvider.create(credentials));
            }

            presigner = presignerBuilder.build();
            log.info("S3 client initialized successfully for bucket: {}", bucketName);
        } catch (Exception e) {
            log.error("Failed to initialize S3 client", e);
            throw new RuntimeException("S3 initialization failed", e);
        }
    }

    /**
     * Generate presigned URL for direct S3 upload with restrictions.
     * URL expires in configured time (default 5 minutes).
     * Includes AES256 encryption when required by bucket policy.
     */
    public String generatePresignedUploadUrl(String s3Key, String contentType, long fileSizeBytes) {
        try {
            PutObjectRequest.Builder requestBuilder = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .contentType(contentType)
                    .contentLength(fileSizeBytes);

            // Add server-side encryption if bucket requires it
            if (requireEncryption) {
                requestBuilder.serverSideEncryption(ServerSideEncryption.AES256);
                log.debug("Encryption (AES256) enabled for presigned URL: {}", s3Key);
            }

            PutObjectRequest putObjectRequest = requestBuilder.build();

            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(presignedUrlExpiryMinutes))
                    .putObjectRequest(putObjectRequest)
                    .build();

            PresignedPutObjectRequest presignedRequest = presigner.presignPutObject(presignRequest);
            String presignedUrl = presignedRequest.url().toString();

            log.info("Presigned URL generated for s3Key: {}, expires in {} minutes, encryption: {}",
                s3Key, presignedUrlExpiryMinutes, requireEncryption);
            return presignedUrl;
        } catch (Exception e) {
            log.error("Error generating presigned URL for s3Key: {}", s3Key, e);
            throw new FileUploadException("Failed to generate presigned URL", "S3_ERROR", e);
        }
    }

    /**
     * Verify file exists in S3 after upload.
     */
    public boolean fileExists(String s3Key) {
        try {
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            HeadObjectResponse response = s3Client.headObject(headObjectRequest);
            log.info("File verified in S3: {}", s3Key);
            return true;
        } catch (NoSuchKeyException e) {
            log.warn("File not found in S3: {}", s3Key);
            return false;
        } catch (Exception e) {
            log.error("Error verifying file in S3: {}", s3Key, e);
            return false;
        }
    }

    /**
     * Get file metadata from S3 (size, content type, etag).
     */
    public HeadObjectResponse getFileMetadata(String s3Key) {
        try {
            HeadObjectRequest headObjectRequest = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            return s3Client.headObject(headObjectRequest);
        } catch (Exception e) {
            log.error("Error getting file metadata from S3: {}", s3Key, e);
            throw new FileUploadException("Failed to retrieve file metadata", "S3_ERROR", e);
        }
    }

    /**
     * Get bucket name.
     */
    public String getBucketName() {
        return bucketName;
    }

    /**
     * Get presigned URL expiry time in minutes.
     */
    public int getPresignedUrlExpiryMinutes() {
        return presignedUrlExpiryMinutes;
    }

    /**
     * Cleanup resources.
     */
    public void close() {
        if (s3Client != null) {
            s3Client.close();
        }
        if (presigner != null) {
            presigner.close();
        }
    }
}

