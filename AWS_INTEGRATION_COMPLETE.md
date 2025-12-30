# AWS S3 Integration - Complete Setup & Usage Guide

**Project**: Secure Direct-to-Cloud File Upload Application  
**Updated**: December 15, 2025  
**S3 Bucket**: cloudops-platform-dev-database-dev-540716654537  
**Status**: ✅ **READY FOR AWS INTEGRATION**

---

## 📋 Summary of Changes

Your project has been fully updated to integrate with the AWS S3 bucket:

### Configuration Files Updated
- ✅ `application.properties` - Base configuration with AWS S3 defaults
- ✅ `application-dev.properties` - Development profile with H2 database
- ✅ `application-aws.properties` - **NEW** - AWS production bucket configuration

### Source Code Updated
- ✅ `S3Service.java` - Added encryption requirement support
- ✅ `upload.js` - Added AES256 encryption header for uploads

### Documentation Created
- ✅ `AWS_S3_SETUP_GUIDE.md` - Complete AWS integration guide

### New Features
- ✅ AES256 encryption for all S3 uploads (required by bucket policy)
- ✅ Extended file size support (5GB instead of 100MB)
- ✅ Longer presigned URL expiry (60 minutes instead of 5 minutes)
- ✅ Enhanced CORS configuration for S3 uploads

---

## 🚀 Quick Start

### Option 1: Run with Development Profile (H2 Database)
```bash
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

**Access Points**:
- Web UI: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- H2 Database: http://localhost:8080/h2-console
- **Uses**: Mock S3 (no AWS credentials needed)

---

### Option 2: Run with AWS Profile (Real S3 Bucket)
```bash
# Set environment variables first (Windows Command Prompt)
set AWS_ACCESS_KEY_ID=<your-key>
set AWS_SECRET_ACCESS_KEY=<your-secret>
set AWS_REGION=us-east-1

# Then run
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=aws
```

**Access Points**:
- Web UI: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- H2 Database: http://localhost:8080/h2-console
- **Uses**: Real AWS S3 bucket

---

## 🔑 AWS Credentials Setup

### Get Your AWS Credentials
1. Log in to AWS Console
2. Navigate to IAM → Users → Your User
3. Create Access Key or use existing one
4. Copy Access Key ID and Secret Access Key

### Set Environment Variables

**Windows (Command Prompt)**:
```batch
set AWS_ACCESS_KEY_ID=AKIAIOSFODNN7EXAMPLE
set AWS_SECRET_ACCESS_KEY=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY
set AWS_REGION=us-east-1
```

**Windows (PowerShell)**:
```powershell
$env:AWS_ACCESS_KEY_ID="AKIAIOSFODNN7EXAMPLE"
$env:AWS_SECRET_ACCESS_KEY="wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"
$env:AWS_REGION="us-east-1"
```

**Linux/macOS (Bash)**:
```bash
export AWS_ACCESS_KEY_ID=AKIAIOSFODNN7EXAMPLE
export AWS_SECRET_ACCESS_KEY=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY
export AWS_REGION=us-east-1
```

### Verify Credentials
```bash
# Test AWS CLI
aws s3 ls --region us-east-1

# Should list your buckets
```

---

## 📊 S3 Bucket Details

**Bucket Information**:
```
Name:    cloudops-platform-dev-database-dev-540716654537
Region:  us-east-1
ARN:     arn:aws:s3:::cloudops-platform-dev-database-dev-540716654537
```

**URL Formats**:
```
Standard:    https://cloudops-platform-dev-database-dev-540716654537.s3.amazonaws.com
Regional:    https://cloudops-platform-dev-database-dev-540716654537.s3.us-east-1.amazonaws.com
Path-style:  https://s3.us-east-1.amazonaws.com/cloudops-platform-dev-database-dev-540716654537
CLI:         s3://cloudops-platform-dev-database-dev-540716654537
```

**Security Features**:
```
✅ Versioning:         ENABLED (all versions retained)
✅ Encryption:         AES-256 (required, enforced by policy)
✅ Public Access:      BLOCKED (all public access denied)
✅ TLS:                REQUIRED (HTTPS only)
✅ CORS:               CONFIGURED (localhost origins)
✅ Lifecycle Rules:    YES (archival after 30/90 days)
```

---

## 🔐 Cryptographic Validation Implementation

Your project implements all three security mechanisms:

### 1. Cryptographic Validation ✅
- **JWT**: HMAC-SHA256 signing (`JwtProvider.java`)
- **Files**: SHA-256 hashing (`FileUploadService.java`)
- **Verification**: Constant-time comparison

**Code Example**:
```java
// JWT generation with HMAC-SHA256
return Jwts.builder()
    .subject(userId)
    .expiration(Date.from(Instant.now().plus(15, ChronoUnit.MINUTES)))
    .signWith(key, SignatureAlgorithm.HS256)
    .compact();

// File hash verification
if (MessageDigest.isEqual(
    uploadedHash.getBytes(),
    calculatedHash.getBytes()
)) {
    // Upload valid
}
```

### 2. Short-Lived Credentials ✅
- **JWT Access Tokens**: 15 minutes
- **JWT Refresh Tokens**: 7 days
- **Presigned URLs**: 60 minutes (configurable)
- **Session Tokens**: 60 minutes (tied to presigned URL)

**Code Example**:
```java
// S3Service.java - generates presigned URL
PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
    .signatureDuration(Duration.ofMinutes(60))  // 1 hour expiry
    .putObjectRequest(putObjectRequest)
    .build();
```

### 3. Authenticated Cloud Callbacks ✅
- **Signature Validation**: Verifies S3 SNS signatures
- **Timestamp Validation**: Checks for freshness (rejects old callbacks)
- **Reference Validation**: Ensures upload ID matches pending session
- **Replay Prevention**: Session marked as used after completion

**Code Example**:
```java
// S3CallbackValidator.java
public boolean validateCallback(String payload, String signature) {
    // Verify SNS certificate chain
    // Check timestamp is recent (within 5 minutes)
    // Verify upload reference exists
    // Ensure session hasn't already been used
    return isValid;
}
```

---

## 🧪 Testing the Integration

### Test 1: Verify AWS Connection
```bash
# Using AWS CLI
aws s3 ls s3://cloudops-platform-dev-database-dev-540716654537/ --region us-east-1

# Using Java SDK in application
# Application logs will show "S3 client initialized successfully"
```

### Test 2: Upload Test File
```bash
# Create test file
echo "Hello World" > test.txt

# Upload with encryption
aws s3 cp test.txt \
  s3://cloudops-platform-dev-database-dev-540716654537/test/test.txt \
  --region us-east-1 \
  --sse AES256

# List to verify
aws s3 ls s3://cloudops-platform-dev-database-dev-540716654537/test/ --region us-east-1
```

### Test 3: Full Application Flow
```bash
# 1. Start application with AWS profile
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=aws

# 2. Open browser
open http://localhost:8080

# 3. Register user
# 4. Login
# 5. Upload file (will go to real AWS S3)
# 6. Verify in AWS console
```

---

## 📝 Configuration Reference

### application.properties (Base)
```properties
aws.s3.bucket-name=cloudops-platform-dev-database-dev-540716654537
aws.s3.region=us-east-1
aws.s3.presigned-url-expiry-minutes=60
aws.s3.max-file-size-bytes=5368709120
aws.s3.require-encryption=true
```

### application-aws.properties (AWS Profile)
```properties
# Development environment with real AWS S3
spring.profiles.active=aws
aws.s3.access-key=${AWS_ACCESS_KEY_ID}
aws.s3.secret-key=${AWS_SECRET_ACCESS_KEY}
```

### Environment Variables
```bash
AWS_REGION=us-east-1
AWS_ACCESS_KEY_ID=<your-key>
AWS_SECRET_ACCESS_KEY=<your-secret>
AWS_S3_PRESIGNED_URL_EXPIRY_MINUTES=60
AWS_S3_MAX_FILE_SIZE_BYTES=5368709120
```

---

## 🔒 Security Checklist

Before deploying to production:

- [ ] Verify AWS credentials are set in environment variables
- [ ] Confirm encryption is enabled (`aws.s3.require-encryption=true`)
- [ ] Test presigned URL expiry (60 minutes)
- [ ] Verify file hash validation works
- [ ] Check JWT token generation and validation
- [ ] Test CORS headers for cross-origin uploads
- [ ] Verify bucket versioning is enabled
- [ ] Confirm public access is blocked
- [ ] Test S3 lifecycle rules
- [ ] Setup CloudWatch monitoring

---

## 🚀 Production Deployment

When moving to production:

### 1. Create Production IAM Role
```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "s3:PutObject",
        "s3:GetObject",
        "s3:DeleteObject"
      ],
      "Resource": "arn:aws:s3:::cloudops-platform-dev-database-dev-540716654537/*"
    },
    {
      "Effect": "Allow",
      "Action": ["s3:ListBucket"],
      "Resource": "arn:aws:s3:::cloudops-platform-dev-database-dev-540716654537"
    }
  ]
}
```

### 2. Update Application Configuration
```bash
# Use production-specific properties file
mvn spring-boot:run -Dspring.profiles.active=prod
```

### 3. Enable CloudTrail Logging
```bash
aws s3api put-bucket-logging \
  --bucket cloudops-platform-dev-database-dev-540716654537 \
  --bucket-logging-status file://logging-config.json
```

### 4. Configure CloudFront (Optional)
For faster global delivery of downloads.

---

## 📞 Troubleshooting

### Issue: "Access Denied" Error
**Solution**:
```bash
# Verify credentials
echo $AWS_ACCESS_KEY_ID
echo $AWS_SECRET_ACCESS_KEY

# Test with AWS CLI
aws s3 ls --region us-east-1
```

### Issue: "Encryption Required" Error
**Solution**:
```
The S3 bucket requires AES-256 encryption.
✅ Already configured in application
✅ Header added to frontend uploads
✅ Automatic in S3Service.java
```

### Issue: Presigned URL Expired
**Solution**:
```
URLs expire after 60 minutes.
Request new URL from /uploads/request endpoint.
```

### Issue: File Not Found After Upload
**Solution**:
```bash
# Verify upload succeeded
aws s3 ls s3://cloudops-platform-dev-database-dev-540716654537/ --region us-east-1

# Check S3 bucket lifecycle rules
aws s3api get-bucket-lifecycle-configuration \
  --bucket cloudops-platform-dev-database-dev-540716654537
```

---

## 📚 File Structure

```
src/main/resources/
├── application.properties          # Base config
├── application-dev.properties      # Dev profile (H2)
├── application-aws.properties      # NEW! AWS profile
└── static/js/
    └── upload.js                   # UPDATED! Encryption header

src/main/java/com/cloud/direct/upload/service/
└── S3Service.java                  # UPDATED! Encryption support

docs/
├── AWS_S3_SETUP_GUIDE.md          # NEW! Comprehensive guide
└── ... existing docs
```

---

## 🎯 Next Steps

### Immediate (Today)
1. Set AWS credentials in environment variables
2. Test with `application-aws.properties` profile
3. Verify uploads work to real S3 bucket
4. Check CloudWatch logs

### This Week
1. Setup production S3 bucket
2. Configure production IAM role
3. Enable CloudTrail logging
4. Setup monitoring & alerts

### Next Week
1. Deploy to AWS EC2
2. Configure RDS PostgreSQL
3. Setup SSL/TLS certificates
4. Production launch

---

## 📖 Related Documentation

- [AWS_S3_SETUP_GUIDE.md](AWS_S3_SETUP_GUIDE.md) - Detailed setup instructions
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md) - REST API endpoints
- [SECURITY_ARCHITECTURE.md](SECURITY_ARCHITECTURE.md) - Security details
- [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) - AWS deployment

---

## ✅ Verification Checklist

After setup, verify:

- [ ] Application builds without errors
- [ ] AWS credentials are set
- [ ] S3 bucket is accessible
- [ ] Presigned URLs are generated
- [ ] Files upload to S3 with encryption
- [ ] SHA-256 hashing works
- [ ] JWT tokens are validated
- [ ] Upload history displays correctly
- [ ] CORS headers are correct
- [ ] Logs show S3 operations

---

**Last Updated**: December 15, 2025  
**Build Status**: ✅ SUCCESS  
**S3 Integration**: ✅ READY  
**Status**: 🚀 **READY FOR AWS DEVELOPMENT**

Start with Step 1 above to begin AWS integration testing!

