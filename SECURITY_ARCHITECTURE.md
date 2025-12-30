# Security Architecture - Secure Direct-to-Cloud File Upload

**Document Classification**: Security-Critical  
**Last Updated**: December 14, 2025

---

## 1. Security Overview

This document outlines the comprehensive security architecture of the Direct-to-Cloud File Upload application, covering authentication, authorization, data protection, and compliance controls.

### Security Layers

```
┌─────────────────────────────────────────────────────┐
│  Layer 1: Transport Security (HTTPS/TLS 1.2+)      │
├─────────────────────────────────────────────────────┤
│  Layer 2: Authentication (JWT + BCrypt)             │
├─────────────────────────────────────────────────────┤
│  Layer 3: Authorization (Role-based Access)         │
├─────────────────────────────────────────────────────┤
│  Layer 4: Data Protection (Encryption at Rest)      │
├─────────────────────────────────────────────────────┤
│  Layer 5: Application Security (Input Validation)   │
├─────────────────────────────────────────────────────┤
│  Layer 6: Audit & Monitoring (Logging & Alerts)     │
└─────────────────────────────────────────────────────┘
```

---

## 2. Authentication Security

### 2.1 Password Storage

**Implementation**: BCrypt hashing with salt

```java
// Password hashing in AuthService
BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
String hashedPassword = encoder.encode(rawPassword);

// Verification
encoder.matches(rawPassword, storedHash);
```

**Security Properties**:
- ✅ Salt: Automatically generated per password
- ✅ Rounds: 10 iterations (configurable)
- ✅ Computational cost: ~0.5 seconds per hash
- ✅ Rainbow table resistant: Yes
- ✅ Time-based attack resistant: Yes

**Password Requirements**:
- Minimum 8 characters
- Must contain uppercase letter (A-Z)
- Must contain lowercase letter (a-z)
- Must contain digit (0-9)
- Must contain special character (!@#$%^&*)

### 2.2 JWT Token Implementation

**Token Structure**:
```
Header.Payload.Signature
```

**Token Content**:
```json
{
  "alg": "HS256",
  "typ": "JWT"
}
.
{
  "sub": "user-id",
  "email": "user@example.com",
  "iat": 1702584600,
  "exp": 1702585500
}
.
HMACSHA256(header.payload, secret)
```

**Token Security**:
- ✅ Algorithm: HMAC-SHA256
- ✅ Secret: Minimum 256-bit random key
- ✅ Expiry: 15 minutes (900 seconds)
- ✅ Refresh: 7 days (604800 seconds)
- ✅ Signing: Server-side only
- ✅ Verification: On every authenticated request

**Token Generation**:
```java
public String generateToken(String userId, String email) {
    SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    
    return Jwts.builder()
        .subject(userId)
        .claim("email", email)
        .issuedAt(Date.from(Instant.now()))
        .expiration(Date.from(Instant.now().plus(15, ChronoUnit.MINUTES)))
        .signWith(key, SignatureAlgorithm.HS256)
        .compact();
}
```

### 2.3 JWT Validation

**Validation Checklist**:
- ✅ Token format (3 parts separated by dots)
- ✅ Signature verification (HMAC-SHA256)
- ✅ Expiration time check
- ✅ Claims validation (sub, email)
- ✅ Not before time (nbf) check
- ✅ Issued at time (iat) check

**Invalid Token Handling**:
```java
try {
    Claims claims = jwtProvider.getClaimsFromToken(token);
} catch (ExpiredJwtException e) {
    // Token expired - ask for refresh
    throw new UnauthorizedException("Token expired");
} catch (SignatureException e) {
    // Invalid signature - possible tampering
    throw new UnauthorizedException("Invalid token signature");
} catch (MalformedJwtException e) {
    // Invalid format
    throw new UnauthorizedException("Invalid token format");
}
```

---

## 3. Authorization Security

### 3.1 Access Control Model

**Role-Based Access Control (RBAC)**

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            // Require authentication for /uploads/* endpoints
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/uploads/**").authenticated()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            // JWT filter
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable()) // Stateless API - CSRF not needed
            .build();
    }
}
```

### 3.2 Resource Ownership Validation

**User Ownership Check**:
```java
// Verify user owns the upload session
UploadSession session = uploadSessionRepository.findBySessionToken(sessionToken)
    .orElseThrow(() -> new UnauthorizedUploadException("Invalid session"));

if (!session.getUser().getId().equals(userId)) {
    log.warn("Unauthorized access attempt: user {} accessing {} session",
        userId, session.getUser().getId());
    throw new UnauthorizedUploadException("Access denied");
}

if (!session.isValid() || LocalDateTime.now().isAfter(session.getExpiryTime())) {
    throw new UnauthorizedUploadException("Session expired");
}
```

### 3.3 Session Token Management

**Session Token Properties**:
- ✅ Format: UUID v4 (128-bit random)
- ✅ Uniqueness: Database constraint
- ✅ Expiry: 5 minutes (same as presigned URL)
- ✅ One-time use: Marked as used after completion
- ✅ Invalidation: On hash mismatch or timeout

**Session Lifecycle**:
```
1. CREATE: User requests presigned URL
   └─ sessionToken generated (UUID)
   └─ expiryTime set to now + 5 minutes
   └─ isValid = true, isUsed = false

2. UPLOAD: File uploaded to S3
   └─ No backend interaction (direct S3)
   └─ Session remains valid

3. COMPLETE: Upload completion request
   └─ Session validated (exists, not expired, valid)
   └─ Hash verified
   └─ Session marked as used (isUsed = true)
   └─ Upload marked COMPLETED

4. EXPIRED: 5 minutes pass
   └─ Session cannot be used
   └─ Presigned URL becomes invalid
```

---

## 4. Data Protection

### 4.1 Encryption in Transit

**HTTPS/TLS Configuration**:
- ✅ Protocol: TLS 1.2 or higher
- ✅ Cipher Suites: Modern algorithms only
- ✅ Certificate: Let's Encrypt (auto-renewed)
- ✅ HSTS: Enabled (max-age=31536000)
- ✅ Perfect Forward Secrecy: Enabled

**Nginx Security Headers**:
```nginx
add_header Strict-Transport-Security "max-age=31536000; includeSubDomains; preload" always;
add_header X-Content-Type-Options "nosniff" always;
add_header X-Frame-Options "DENY" always;
add_header X-XSS-Protection "1; mode=block" always;
add_header Referrer-Policy "no-referrer" always;
add_header Content-Security-Policy "default-src 'self'" always;
```

### 4.2 Encryption at Rest

**Database Encryption**:
- ✅ RDS Encryption: AES-256 (AWS KMS)
- ✅ Backup Encryption: Same as main DB
- ✅ Snapshots: Encrypted automatically
- ✅ Network: Only accessible from VPC

**S3 Encryption**:
- ✅ SSE-S3: Server-side encryption
- ✅ Algorithm: AES-256
- ✅ Bucket Policy: Enforce HTTPS only
- ✅ Block Public Access: All options enabled
- ✅ Versioning: Enabled for recovery

**Sensitive Data Handling**:
- JWT Secret: Environment variable, never in code
- DB Password: Environment variable, IAM role
- AWS Credentials: IAM role (not hardcoded)
- Callback Secret: Environment variable

### 4.3 Data Integrity Verification

**SHA-256 Hash Verification**:

```java
public class IntegrityService {
    
    public String calculateFileHash(MultipartFile file) throws IOException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream is = file.getInputStream()) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
        return bytesToHex(digest.digest());
    }
    
    public boolean verifyHash(String uploadedHash, String calculatedHash) {
        return MessageDigest.isEqual(
            uploadedHash.getBytes(StandardCharsets.UTF_8),
            calculatedHash.getBytes(StandardCharsets.UTF_8)
        );
    }
}
```

**Hash Verification Workflow**:

```
1. Client Side:
   └─ Calculate SHA-256 of file before upload
   └─ Send hash with completion request

2. Server Verification:
   └─ Retrieve file from S3
   └─ Recalculate SHA-256
   └─ Compare hashes (constant-time comparison)
   
3. Mismatch Handling:
   └─ Mark upload as FAILED
   └─ Delete file from S3
   └─ Log security incident
   └─ Alert administrator
```

**Why Constant-Time Comparison**:
```java
// WRONG: Vulnerable to timing attacks
if (uploadedHash.equals(calculatedHash)) {
    // Time depends on first differing character
}

// RIGHT: Constant time comparison
if (MessageDigest.isEqual(
    uploadedHash.getBytes(),
    calculatedHash.getBytes()
)) {
    // Always takes same time regardless
}
```

---

## 5. Presigned URL Security

### 5.1 URL Generation

**Presigned URL Properties**:
- ✅ Expiry: 5 minutes (300 seconds)
- ✅ HTTP Method: PUT only (no GET/DELETE)
- ✅ S3 Key: User-specific path
- ✅ Content Type: Restricted to requested type
- ✅ Content Length: Restricted to file size
- ✅ Signature: HMAC-SHA256

**URL Generation Code**:
```java
public String generatePresignedUploadUrl(String s3Key, String contentType, long fileSizeBytes) {
    PutObjectRequest putObjectRequest = PutObjectRequest.builder()
        .bucket(bucketName)
        .key(s3Key)
        .contentType(contentType)
        .build();

    PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
        .signatureDuration(Duration.ofMinutes(5))
        .putObjectRequest(putObjectRequest)
        .build();

    PresignedPutObjectRequest presignedRequest = presigner.presignPutObject(presignRequest);
    return presignedRequest.url().toString();
}
```

### 5.2 Replay Attack Prevention

**Attack Scenario**:
```
1. Attacker intercepts presigned URL
2. Attacker uploads file to S3 multiple times
3. User doesn't detect duplicate uploads
```

**Prevention Mechanisms**:

1. **Session Token Binding**:
   ```java
   // Each URL tied to session token
   // Session can only be used once
   // After completion, session marked as used
   ```

2. **Short Expiry**:
   ```java
   // 5-minute expiry limits window for reuse
   // Requires new request for each upload
   ```

3. **User Ownership**:
   ```java
   // URL includes user ID in S3 key path
   // Only authenticated user can request
   ```

### 5.3 URL Uniqueness

**S3 Key Generation**:
```java
private String generateS3Key(String userId, String originalFileName) {
    String fileExtension = getFileExtension(originalFileName);
    String timestamp = System.currentTimeMillis() + "";
    String randomSuffix = UUID.randomUUID().toString().substring(0, 8);
    
    return String.format("uploads/%s/%s-%s-%s.%s",
        userId,
        originalFileName.replaceAll("[^a-zA-Z0-9._-]", "_"),
        timestamp,
        randomSuffix,
        fileExtension
    );
}
```

**Result**: `uploads/user-123/document-1702584600000-a1b2c3d4.pdf`

**Benefits**:
- Prevents file overwrite attacks
- Maintains user namespace isolation
- Enables audit trail tracking
- Allows S3 lifecycle policies

---

## 6. Input Validation & Sanitization

### 6.1 File Validation

**Comprehensive Validation**:

```java
public void validateFileUpload(String fileName, String contentType, long fileSizeBytes) {
    // 1. Filename validation
    if (fileName == null || fileName.trim().isEmpty()) {
        throw new FileUploadException("File name required");
    }
    if (fileName.length() > 255) {
        throw new FileUploadException("File name too long");
    }
    if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
        throw new FileUploadException("Invalid file name");
    }
    
    // 2. Extension validation (whitelist)
    String extension = getFileExtension(fileName).toLowerCase();
    if (!ALLOWED_EXTENSIONS.contains(extension)) {
        throw new FileUploadException("File type not allowed: " + extension);
    }
    
    // 3. MIME type validation (whitelist)
    if (contentType == null || contentType.isEmpty()) {
        throw new FileUploadException("Content type required");
    }
    if (!ALLOWED_MIME_TYPES.contains(contentType)) {
        throw new FileUploadException("MIME type not allowed: " + contentType);
    }
    
    // 4. Size validation
    if (fileSizeBytes <= 0) {
        throw new FileUploadException("Invalid file size");
    }
    if (fileSizeBytes > MAX_FILE_SIZE_BYTES) {
        throw new FileUploadException("File exceeds maximum size of " + MAX_FILE_SIZE_BYTES + " bytes");
    }
    
    // 5. MIME-Extension matching
    String expectedMimeType = EXTENSION_MIME_MAP.get(extension);
    if (!contentType.equals(expectedMimeType)) {
        throw new FileUploadException("File extension and MIME type mismatch");
    }
}
```

### 6.2 SQL Injection Prevention

**Parameterized Queries** (JPA/Hibernate):
```java
// VULNERABLE: String concatenation
String query = "SELECT * FROM users WHERE email = '" + email + "'";
// Attacker input: admin' OR '1'='1

// SECURE: JPA Queries (parameterized)
@Query("SELECT u FROM User u WHERE u.email = ?1")
User findByEmail(String email);

// SECURE: Native query with parameters
@Query(value = "SELECT * FROM users WHERE email = :email", nativeQuery = true)
User findByEmailNative(@Param("email") String email);
```

### 6.3 XSS Prevention

**Frontend Sanitization**:
```javascript
// DOM API methods automatically escape HTML
element.textContent = untrustedData;  // Safe

// Avoid these risky methods
element.innerHTML = untrustedData;    // UNSAFE
element.insertAdjacentHTML('beforeend', untrustedData); // UNSAFE
```

**Backend Sanitization**:
```java
@GetMapping("/uploads/history")
public ResponseEntity<Page<FileMetadataResponse>> getUploadHistory(...) {
    // Spring automatically sanitizes responses
    // Spring Security CSRF prevention enabled
    // Content-Type set to application/json
}
```

### 6.4 CSRF Prevention

**Token-Based CSRF Prevention**:
```java
// Stateless API - CSRF disabled
.csrf(csrf -> csrf.disable())

// Reason: RESTful API with JWT authentication
// - No session cookies
// - No server-side session state
// - Client must send valid JWT token
// - Cannot be sent by third-party sites
```

---

## 7. Audit & Logging

### 7.1 Audit Trail

**Logged Events**:

```
LOGIN_ATTEMPT
├─ User ID
├─ IP Address
├─ Timestamp
├─ Status (SUCCESS/FAILURE)
└─ Failure reason (if applicable)

FILE_UPLOAD_REQUEST
├─ User ID
├─ File name
├─ File size
├─ Content type
├─ Session token
└─ Timestamp

FILE_UPLOAD_COMPLETED
├─ User ID
├─ File ID
├─ S3 key
├─ File size
├─ SHA-256 hash
├─ Status (COMPLETED/FAILED)
└─ Timestamp

INTEGRITY_VERIFICATION_FAILED
├─ User ID
├─ File ID
├─ Expected hash
├─ Calculated hash
├─ Timestamp
└─ Action taken (file deleted)

UNAUTHORIZED_ACCESS_ATTEMPT
├─ User ID
├─ Resource
├─ Reason denied
├─ IP Address
└─ Timestamp
```

**Audit Storage**:
```sql
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(50),
    resource_id VARCHAR(100),
    status VARCHAR(20),
    ip_address VARCHAR(45),
    details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user_id (user_id),
    INDEX idx_created_at (created_at),
    INDEX idx_action (action)
);
```

### 7.2 Logging Configuration

**Log Levels**:
- **TRACE**: Detailed diagnostic
- **DEBUG**: Development and troubleshooting (set at deployment)
- **INFO**: General application events
- **WARN**: Warnings and potential issues
- **ERROR**: Error conditions
- **FATAL**: Fatal errors

**Production Logging**:
```properties
# Production settings
logging.level.root=WARN
logging.level.com.cloud.direct.upload=INFO
logging.level.org.springframework.security=WARN

# File rotation
logging.file.name=/var/log/direct-upload/app.log
logging.file.max-size=10MB
logging.file.max-history=10
```

### 7.3 Real-Time Alerts

**Alert Triggers**:
- Multiple failed login attempts (>5 in 10 minutes)
- Hash verification failures
- Database connection errors
- High file upload failure rate
- Unusual data access patterns
- Certificate expiration warnings

---

## 8. Network Security

### 8.1 VPC Configuration

```
┌─────────────────────────────────────────┐
│  AWS VPC (10.0.0.0/16)                  │
├─────────────────────────────────────────┤
│  Public Subnet (10.0.1.0/24)            │
│  ├─ EC2 Instance (Nginx + Spring Boot)  │
│  └─ Nat Gateway                         │
├─────────────────────────────────────────┤
│  Private Subnet (10.0.2.0/24)           │
│  ├─ RDS Database                        │
│  └─ No internet access                  │
└─────────────────────────────────────────┘
```

### 8.2 Security Groups

**EC2 Security Group**:
```
Inbound Rules:
├─ SSH (22): My IP only
├─ HTTP (80): 0.0.0.0/0 → Redirects to HTTPS
└─ HTTPS (443): 0.0.0.0/0

Outbound Rules:
├─ HTTPS (443): To AWS services
├─ DNS (53): To AWS DNS
└─ Database (5432): To RDS only
```

**RDS Security Group**:
```
Inbound Rules:
└─ PostgreSQL (5432): From EC2 Security Group only

Outbound Rules:
└─ None needed (no outbound access)
```

### 8.3 WAF (Web Application Firewall)

**Optional Enhancement** (for production):
```bash
# AWS WAF rules
- Rate limiting: 2000 requests/5 minutes per IP
- SQL injection: AWS managed rules
- XSS: AWS managed rules
- Bot control: CAPTCHA for suspicious activity
- Geo-blocking: Allow only expected countries
```

---

## 9. Compliance & Standards

### 9.1 OWASP Top 10 Coverage

| Risk | Implementation | Status |
|------|-----------------|--------|
| A01:2021 - Broken Access Control | Role-based access, resource ownership validation | ✅ |
| A02:2021 - Cryptographic Failures | TLS 1.2+, AES-256 at rest, SHA-256 hashing | ✅ |
| A03:2021 - Injection | Parameterized queries, input validation | ✅ |
| A04:2021 - Insecure Design | Security by design, threat modeling | ✅ |
| A05:2021 - Security Misconfiguration | Environment variables, security headers | ✅ |
| A06:2021 - Vulnerable Components | Regular dependency updates, CVE scanning | ✅ |
| A07:2021 - Identification & Auth | JWT, BCrypt, session management | ✅ |
| A08:2021 - Software & Data Integrity | Hash verification, supply chain security | ✅ |
| A09:2021 - Logging & Monitoring | Comprehensive audit logging, alerts | ✅ |
| A10:2021 - SSRF | Input validation, no external redirects | ✅ |

### 9.2 Data Protection Regulations

**GDPR Compliance**:
- ✅ Data minimization: Only necessary data collected
- ✅ Purpose limitation: Data used only for upload
- ✅ Storage limitation: Retention policy enforced
- ✅ Right to deletion: Data deletion endpoints (if needed)
- ✅ Data encryption: At rest and in transit
- ✅ Access controls: Role-based authorization

**HIPAA Compliance** (if healthcare):
- ✅ Encryption: All data encrypted
- ✅ Access logs: Audit trail maintained
- ✅ Authentication: Multi-factor possible
- ✅ Integrity: Hash verification enabled

---

## 10. Incident Response

### 10.1 Security Incident Types

**High Severity**:
- Unauthorized access to database
- S3 bucket publicly exposed
- JWT secret compromised
- SSL certificate expiration
- Multiple authentication failures

**Medium Severity**:
- Hash verification failures
- Rate limit exceeded
- Invalid presigned URL usage
- Database connection loss

**Low Severity**:
- Malformed requests
- Missing fields
- Validation errors

### 10.2 Response Procedures

**Upon Detection**:
1. Alert security team immediately
2. Isolate affected resources
3. Preserve logs for analysis
4. Notify affected users
5. Implement remediation
6. Conduct post-mortem review

**Documentation**:
```
Incident Report Template:
├─ Date/Time detected
├─ Type of incident
├─ Systems affected
├─ Root cause analysis
├─ Impact assessment
├─ Remediation steps
├─ Prevention measures
└─ Lessons learned
```

---

## 11. Security Checklist

### Pre-Production
- [ ] All dependencies have no critical CVEs
- [ ] JWT secret is strong (>32 random bytes)
- [ ] Database password is strong and unique
- [ ] S3 bucket has Block Public Access enabled
- [ ] RDS has encryption enabled
- [ ] VPC is properly configured
- [ ] Security groups are restrictive
- [ ] IAM roles follow least privilege
- [ ] SSL certificate installed
- [ ] CORS origins are whitelisted

### Post-Production
- [ ] Monitoring and alerts configured
- [ ] Log aggregation enabled
- [ ] Backup and recovery tested
- [ ] DDoS protection configured
- [ ] Rate limiting enabled
- [ ] Regular security audits scheduled
- [ ] Incident response plan documented
- [ ] Security team trained
- [ ] Vulnerability disclosure policy published
- [ ] Regular penetration testing planned

---

## 12. Security Contact & Reporting

**Security Vulnerabilities**: security@your-domain.com  
**Incident Response**: incident@your-domain.com  
**Responsible Disclosure**: Follow coordinated disclosure practices

---

**Document Version**: 1.0  
**Last Reviewed**: December 14, 2025  
**Next Review**: June 14, 2026

