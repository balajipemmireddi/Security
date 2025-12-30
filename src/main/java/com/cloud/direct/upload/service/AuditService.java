package com.cloud.direct.upload.service;

import com.cloud.direct.upload.entity.AuditLog;
import com.cloud.direct.upload.entity.User;
import com.cloud.direct.upload.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Service for audit logging of security events.
 * Tracks user actions, authentication attempts, and upload operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Log audit event with optional user.
     */
    public void logAudit(User user, String action, String result, String details) {
        try {
            HttpServletRequest request = getHttpServletRequest();

            AuditLog auditLog = AuditLog.builder()
                    .user(user)
                    .action(action)
                    .result(result)
                    .details(details)
                    .ipAddress(getClientIpAddress(request))
                    .userAgent(request != null ? request.getHeader("User-Agent") : "Unknown")
                    .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created: action={}, result={}, user={}", action, result,
                    user != null ? user.getId() : "UNKNOWN");
        } catch (Exception e) {
            log.error("Failed to create audit log", e);
            // Don't throw exception to prevent audit failures from disrupting main operations
        }
    }

    /**
     * Log audit event without user context (e.g., registration).
     */
    public void logAudit(String action, String result, String details) {
        logAudit(null, action, result, details);
    }

    /**
     * Get current HTTP request from request context.
     */
    private HttpServletRequest getHttpServletRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            log.warn("Failed to get HTTP request from context", e);
            return null;
        }
    }

    /**
     * Extract client IP address from request headers.
     * Handles X-Forwarded-For and X-Real-IP headers for proxy scenarios.
     */
    private String getClientIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "UNKNOWN";
        }

        String[] headerNames = {"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP", "WL-Proxy-Client-IP", "HTTP_CLIENT_IP"};

        for (String headerName : headerNames) {
            String headerValue = request.getHeader(headerName);
            if (headerValue != null && !headerValue.isEmpty()) {
                // X-Forwarded-For can contain multiple IPs, take the first one
                return headerValue.split(",")[0].trim();
            }
        }

        return request.getRemoteAddr();
    }
}

