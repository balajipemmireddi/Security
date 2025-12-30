package com.cloud.direct.upload.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Service for cryptographic signature generation and verification.
 * Used for secure callback validation and replay attack prevention.
 */
@Slf4j
@Service
public class SignatureService {

    @Value("${app.security.callback-secret}")
    private String callbackSecret;

    @Value("${app.security.request-signature-validity-seconds}")
    private long signatureValiditySeconds;

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    /**
     * Generate HMAC-SHA256 signature for callback verification.
     */
    public String generateSignature(String data) {
        try {
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    callbackSecret.getBytes(StandardCharsets.UTF_8),
                    0,
                    callbackSecret.getBytes(StandardCharsets.UTF_8).length,
                    HMAC_ALGORITHM
            );

            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(secretKeySpec);

            byte[] macData = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getEncoder().encodeToString(macData);

            log.debug("Signature generated successfully");
            return signature;
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.error("Error generating signature", e);
            throw new RuntimeException("Failed to generate signature", e);
        }
    }

    /**
     * Verify HMAC-SHA256 signature.
     */
    public boolean verifySignature(String data, String providedSignature) {
        try {
            String computedSignature = generateSignature(data);
            boolean isValid = constantTimeEquals(computedSignature, providedSignature);

            if (!isValid) {
                log.warn("Signature verification failed: provided signature does not match computed signature");
            } else {
                log.debug("Signature verification successful");
            }

            return isValid;
        } catch (Exception e) {
            log.error("Error verifying signature", e);
            return false;
        }
    }

    /**
     * Constant-time string comparison to prevent timing attacks.
     */
    private boolean constantTimeEquals(String a, String b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }

        byte[] aBytes = a.getBytes(StandardCharsets.UTF_8);
        byte[] bBytes = b.getBytes(StandardCharsets.UTF_8);

        int result = 0;
        result |= aBytes.length ^ bBytes.length;

        for (int i = 0; i < Math.min(aBytes.length, bBytes.length); i++) {
            result |= aBytes[i] ^ bBytes[i];
        }

        return result == 0;
    }

    /**
     * Get signature validity period in seconds.
     */
    public long getSignatureValiditySeconds() {
        return signatureValiditySeconds;
    }
}

