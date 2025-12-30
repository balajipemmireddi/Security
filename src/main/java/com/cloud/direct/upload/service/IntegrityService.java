package com.cloud.direct.upload.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Service;

import java.io.InputStream;

/**
 * Service for cryptographic integrity verification using SHA-256.
 * Validates file hashes to detect tampering and ensure data integrity.
 */
@Slf4j
@Service
public class IntegrityService {

    /**
     * Compute SHA-256 hash of input stream.
     * Reads stream in chunks to handle large files efficiently.
     */
    public String computeHash(InputStream inputStream) {
        try {
            String hash = DigestUtils.sha256Hex(inputStream);
            log.debug("SHA-256 hash computed successfully");
            return hash;
        } catch (Exception e) {
            log.error("Error computing SHA-256 hash", e);
            throw new RuntimeException("Failed to compute file hash", e);
        }
    }

    /**
     * Verify that uploaded hash matches computed hash.
     */
    public boolean verifyHashMatch(String uploadedHash, String computedHash) {
        boolean matches = uploadedHash.equalsIgnoreCase(computedHash);

        if (!matches) {
            log.warn("Hash mismatch - uploaded: {}, computed: {}", uploadedHash, computedHash);
        } else {
            log.debug("Hash verification successful");
        }

        return matches;
    }

    /**
     * Validate hash format (64 character hex string for SHA-256).
     */
    public boolean isValidSha256Format(String hash) {
        return hash != null && hash.matches("^[a-fA-F0-9]{64}$");
    }
}

