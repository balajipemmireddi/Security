# AWS S3 Integration Setup Guide

**Updated**: December 15, 2025  
**S3 Bucket**: cloudops-platform-dev-database-dev-540716654537  
**Region**: us-east-1

---

## 🚀 Quick Start with AWS S3

### Step 1: Get AWS Credentials

Your AWS S3 bucket details:
- **Bucket Name**: cloudops-platform-dev-database-dev-540716654537
- **Region**: us-east-1
- **ARN**: arn:aws:s3:::cloudops-platform-dev-database-dev-540716654537
- **Available IAM Roles**:
  - Admin: arn:aws:iam::540716654537:role/platform-dev-admin-role
  - Developer: arn:aws:iam::540716654537:role/platform-dev-developer-role
  - ReadOnly: arn:aws:iam::540716654537:role/platform-dev-readonly-role

### Step 2: Set Environment Variables

**Windows Command Prompt**:
```batch
set AWS_REGION=us-east-1
set AWS_DEFAULT_REGION=us-east-1
set AWS_ACCESS_KEY_ID=<your-access-key>
set AWS_SECRET_ACCESS_KEY=<your-secret-key>
set S3_BUCKET_NAME=cloudops-platform-dev-database-dev-540716654537
```

**Windows PowerShell**:
```powershell
$env:AWS_REGION="us-east-1"
$env:AWS_DEFAULT_REGION="us-east-1"
$env:AWS_ACCESS_KEY_ID="<your-access-key>"
$env:AWS_SECRET_ACCESS_KEY="<your-secret-key>"
$env:S3_BUCKET_NAME="cloudops-platform-dev-database-dev-540716654537"
```

**Linux/macOS**:
```bash
export AWS_REGION=us-east-1
export AWS_DEFAULT_REGION=us-east-1
export AWS_ACCESS_KEY_ID=<your-access-key>
export AWS_SECRET_ACCESS_KEY=<your-secret-key>
export S3_BUCKET_NAME=cloudops-platform-dev-database-dev-540716654537
```

### Step 3: Run Application with AWS Profile

**Option A: Using aws profile**:
```bash
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"
mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=aws'
```

**Option B: Using Java directly**:
```bash
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=aws
```

**Option C: Using Docker**:
```bash
docker run -p 8080:8080 \
  -e AWS_REGION=us-east-1 \
  -e AWS_ACCESS_KEY_ID=<your-key> \
  -e AWS_SECRET_ACCESS_KEY=<your-secret> \
  direct-upload:latest
```

---

## 📋 S3 Bucket Security Features

✅ **Versioning Enabled**
- All object versions retained
- Automatic rollback capability

✅ **Server-Side Encryption (AES-256)**
- Required for all uploads
- Enforced by bucket policy
- Transparent to application

✅ **Public Access Blocked**
- All public ACLs denied
- All public bucket policies denied
- Secure by default

✅ **TLS Required**
- HTTP requests automatically redirected to HTTPS
- Secure in-flight data protection

✅ **CORS Configured**
- Allows presigned URL uploads from:
  - https://localhost:*
  - http://localhost:*
- Headers exposed: ETag, Content-Length, x-amz-server-side-encryption

✅ **Lifecycle Rules**
- Objects → Infrequent Access after 30 days
- Objects → Glacier after 90 days
- Old versions expire after 90 days

---

## 🔧 Application Configuration

The application has been updated to use:

**Properties File**: `application-aws.properties`

**S3 Configuration**:
```properties
aws.s3.bucket-name=cloudops-platform-dev-database-dev-540716654537
aws.s3.region=us-east-1
aws.s3.presigned-url-expiry-minutes=60
aws.s3.max-file-size-bytes=5368709120
aws.s3.require-encryption=true
```

**Key Features**:
- Presigned URL expiry: **60 minutes** (1 hour)
- Max file size: **5GB** (5368709120 bytes)
- Encryption: **Required** (AES256)
- File types: Images, PDFs, Documents, JSON, XML, etc.

---

## 📡 Presigned URL Generation

The application automatically generates presigned URLs with:
- **Encryption header**: x-amz-server-side-encryption: AES256
- **Content-Type restrictions**: Prevents wrong file type uploads
- **Content-Length restrictions**: Prevents file size manipulation
- **Short expiry**: 60 minutes (can be configured)

**Java Example**:
```java
// Automatic in application
String presignedUrl = s3Service.generatePresignedUploadUrl(
    "uploads/user-123/document.pdf",
    "application/pdf",
    1048576  // 1MB
);
```

**Generated URL includes**:
- Signature for verification
- Bucket name
- S3 key
- Expiration timestamp
- Encryption requirement

---

## 📤 Upload Flow with AWS

### Client-Side (JavaScript/Browser)

```javascript
// 1. Request presigned URL from backend
const response = await fetch('http://localhost:8080/uploads/request', {
  method: 'POST',
  headers: {
    'Authorization': `Bearer ${jwtToken}`,
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    fileName: 'document.pdf',
    contentType: 'application/pdf',
    fileSizeBytes: 1048576
  })
});

const { presignedUrl, sessionToken } = await response.json();

// 2. Upload directly to S3 using presigned URL
const uploadResponse = await fetch(presignedUrl, {
  method: 'PUT',
  body: fileBlob,
  headers: {
    'Content-Type': 'application/pdf',
    'x-amz-server-side-encryption': 'AES256'  // Required!
  }
});

if (uploadResponse.ok) {
  // 3. Calculate file hash
  const fileHash = await calculateSha256(fileBlob);
  
  // 4. Notify backend of completion
  await fetch('http://localhost:8080/uploads/complete', {
    method: 'POST',
    headers: {
      'Authorization': `Bearer ${jwtToken}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      sessionToken: sessionToken,
      sha256Hash: fileHash
    })
  });
}
```

### Backend Process

```
1. User requests presigned URL
   ↓
2. Backend validates user & file
   ↓
3. Backend generates presigned URL with encryption
   ↓
4. URL sent to client
   ↓
5. Client uploads to S3 directly
   ↓
6. Client calculates SHA-256 hash
   ↓
7. Client notifies backend of completion
   ↓
8. Backend verifies file in S3
   ↓
9. Backend verifies hash
   ↓
10. Upload marked as COMPLETED
```

---

## 🧪 Testing with AWS CLI

### Test Upload
```bash
# Create test file
echo "Hello World" > test.txt

# Upload to S3 (with encryption)
aws s3 cp test.txt \
  s3://cloudops-platform-dev-database-dev-540716654537/test/test.txt \
  --region us-east-1 \
  --sse AES256

# Verify upload
aws s3 ls s3://cloudops-platform-dev-database-dev-540716654537/test/ \
  --region us-east-1
```

### Test Download
```bash
aws s3 cp \
  s3://cloudops-platform-dev-database-dev-540716654537/test/test.txt \
  test-download.txt \
  --region us-east-1
```

### List Objects
```bash
aws s3 ls s3://cloudops-platform-dev-database-dev-540716654537/ \
  --region us-east-1 \
  --recursive
```

---

## 🔐 Security Best Practices

### ✅ DO
- ✅ Always set AWS credentials via environment variables
- ✅ Use IAM roles in production (not access keys)
- ✅ Verify encryption header in all uploads
- ✅ Use short-lived presigned URLs (60 min max)
- ✅ Validate file hashes after upload
- ✅ Implement rate limiting
- ✅ Enable bucket versioning
- ✅ Use least-privilege IAM policies

### ❌ DON'T
- ❌ Don't commit AWS credentials to git
- ❌ Don't use long-lived presigned URLs
- ❌ Don't disable encryption
- ❌ Don't allow public bucket access
- ❌ Don't skip file validation
- ❌ Don't expose bucket credentials in frontend
- ❌ Don't disable versioning
- ❌ Don't use root AWS credentials

---

## 🚨 Troubleshooting

### Issue: Access Denied (403)
```
Solution: Verify AWS credentials and IAM permissions
- Check AWS_ACCESS_KEY_ID is correct
- Check AWS_SECRET_ACCESS_KEY is correct
- Verify IAM user has S3 permissions
- Check bucket policy allows your IAM user
```

### Issue: Encryption Required Error
```
Solution: Add encryption header to uploads
- Ensure x-amz-server-side-encryption: AES256 header is sent
- Check application property: aws.s3.require-encryption=true
- S3 bucket policy requires encryption
```

### Issue: File Not Found After Upload
```
Solution: Verify upload completed successfully
- Check HTTP response status (200/201)
- Verify file appears in S3 bucket (aws s3 ls)
- Check S3 bucket lifecycle rules haven't archived file yet
- Verify presigned URL expiry hasn't elapsed
```

### Issue: Presigned URL Expired
```
Solution: Request new presigned URL
- URLs expire after 60 minutes
- Call /uploads/request endpoint again
- Use returned presigned URL immediately
```

---

## 📊 Monitoring & Logging

### Application Logs
```bash
# View logs in real-time
tail -f logs/aws-development.log

# On Windows PowerShell
Get-Content logs/aws-development.log -Tail 50 -Wait
```

### S3 Operations Logging
```bash
# Enable AWS SDK debug logging (add to application)
logging.level.software.amazon.awssdk=DEBUG
```

### CloudWatch Logs (AWS Console)
```
Navigate to:
CloudWatch → Log Groups → /aws/s3/cloudops-platform-dev
```

---

## 🔄 Deployment to Production

When moving to production:

1. **IAM Configuration**
   - Create production IAM role
   - Grant only necessary S3 permissions
   - Use role instead of access keys

2. **S3 Configuration**
   - Create production bucket
   - Update bucket name in properties
   - Configure production CORS origins
   - Enable CloudTrail logging

3. **SSL/TLS**
   - Ensure HTTPS only
   - Update presigned URL generation

4. **Monitoring**
   - Enable CloudWatch metrics
   - Setup CloudTrail logging
   - Configure alerts for failures

5. **Secrets Management**
   - Use AWS Secrets Manager
   - Rotate credentials regularly
   - Never commit credentials

---

## 📞 Support

**AWS S3 Bucket Owner**: Platform Team (svccloudops@gmail.com)  
**Budget Alert**: svccloudops@gmail.com  
**Monthly Budget**: $5 USD  
**Terraform Stack**: stacks/aws/dev/core  
**Module**: modules/aws/s3  

---

## Useful Links

- **S3 Bucket URL**: https://s3.console.aws.amazon.com/s3/buckets/cloudops-platform-dev-database-dev-540716654537
- **AWS Documentation**: https://docs.aws.amazon.com/s3/
- **Presigned URLs**: https://docs.aws.amazon.com/AmazonS3/latest/userguide/PresignedUrlUploadObject.html
- **S3 Security**: https://docs.aws.amazon.com/AmazonS3/latest/userguide/security.html

---

**Last Updated**: December 15, 2025  
**Profile Name**: aws  
**Configuration File**: application-aws.properties  
**Status**: ✅ Ready for Development & Production

