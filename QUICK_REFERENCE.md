# AWS S3 Integration - Quick Reference Card

**Updated**: December 15, 2025  
**Status**: ✅ **READY TO USE**

---

## 🚀 QUICK START (3 Steps)

### Step 1: Set Credentials
```bash
# Windows Command Prompt
set AWS_ACCESS_KEY_ID=<your-key>
set AWS_SECRET_ACCESS_KEY=<your-secret>
set AWS_REGION=us-east-1

# Windows PowerShell
$env:AWS_ACCESS_KEY_ID="<your-key>"
$env:AWS_SECRET_ACCESS_KEY="<your-secret>"
$env:AWS_REGION="us-east-1"

# Linux/macOS
export AWS_ACCESS_KEY_ID=<your-key>
export AWS_SECRET_ACCESS_KEY=<your-secret>
export AWS_REGION=us-east-1
```

### Step 2: Run Application
```bash
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=aws
```

### Step 3: Test
```
Open: http://localhost:8080
Register → Login → Upload File → Done!
```

---

## 📌 QUICK REFERENCE

### S3 Bucket
```
Name:       cloudops-platform-dev-database-dev-540716654537
Region:     us-east-1
Encryption: AES-256 (Required)
Max Size:   5GB
URL Expiry: 60 minutes
```

### API Endpoints
```
POST   /api/auth/register      Register user
POST   /api/auth/login         Login
POST   /uploads/request        Request presigned URL
POST   /uploads/complete       Complete upload
GET    /uploads/history        Get history
GET    /swagger-ui.html        API docs
```

### Profiles
```
--spring.profiles.active=dev    Use H2 database (local)
--spring.profiles.active=aws    Use real AWS S3 (production)
```

### Environment Variables
```
Required:
  AWS_ACCESS_KEY_ID
  AWS_SECRET_ACCESS_KEY
  AWS_REGION

Optional:
  AWS_S3_PRESIGNED_URL_EXPIRY_MINUTES
  AWS_S3_MAX_FILE_SIZE_BYTES
  JWT_SECRET
  CALLBACK_SECRET
```

---

## 🔐 Security Features

### All 3 Mechanisms Implemented
✅ **Cryptographic Validation**
   - JWT: HMAC-SHA256
   - Files: SHA-256
   - S3: AES-256

✅ **Short-Lived Credentials**
   - Access Token: 15 min
   - Presigned URL: 60 min
   - Refresh Token: 7 days

✅ **Cloud Callbacks**
   - Signature validation
   - Timestamp check
   - Reference validation
   - Replay prevention

---

## 📂 Important Files

### Configuration
```
application.properties         Base config
application-dev.properties    Development
application-aws.properties    Production (AWS)
```

### Code
```
S3Service.java                S3 operations (encryption)
upload.js                     Frontend uploads (header)
```

### Documentation
```
AWS_INTEGRATION_COMPLETE.md    Complete guide ⭐ START HERE
AWS_INTEGRATION_SUMMARY.md     What changed
AWS_S3_SETUP_GUIDE.md          Detailed setup
AWS_DOCUMENTATION_INDEX.md     Navigation
CHANGE_LOG.md                  All changes
```

---

## 🧪 Quick Tests

### Test AWS CLI Access
```bash
aws s3 ls s3://cloudops-platform-dev-database-dev-540716654537/ --region us-east-1
```

### Test Upload
```bash
echo "Hello World" > test.txt
aws s3 cp test.txt \
  s3://cloudops-platform-dev-database-dev-540716654537/test/ \
  --region us-east-1 --sse AES256
```

### Test Health
```bash
curl http://localhost:8080/actuator/health
```

### Test API
```
Open: http://localhost:8080/swagger-ui.html
Or: http://localhost:8080/v3/api-docs (JSON)
```

---

## 🎯 By Profile

### Development (--spring.profiles.active=dev)
- Database: H2 in-memory
- S3: Mock (no AWS needed)
- Good for: Local testing

### AWS (--spring.profiles.active=aws)
- Database: H2 in-memory
- S3: Real AWS bucket
- Good for: Integration testing, development

### Production (future)
- Database: RDS PostgreSQL
- S3: Real AWS bucket
- Good for: Live environment

---

## 🚨 Common Issues

| Issue | Solution |
|-------|----------|
| Access Denied | Check AWS credentials and IAM permissions |
| Build Error | Run: `mvn clean package -DskipTests` |
| Port 8080 in use | Kill process: `taskkill /PID <PID> /F` |
| Presigned URL expired | Request new URL from /uploads/request |
| Encryption error | Already configured, auto-handled |

---

## 📊 Configuration Summary

| Setting | Dev | AWS |
|---------|-----|-----|
| Database | H2 | H2 |
| Bucket | direct-upload-bucket | cloudops-... |
| Encryption | false | true |
| URL Expiry | 5 min | 60 min |
| Max Size | 100MB | 5GB |

---

## 🔗 Useful Links

### AWS Console
- **S3**: https://s3.console.aws.amazon.com/s3/
- **IAM**: https://console.aws.amazon.com/iam/
- **CloudWatch**: https://console.aws.amazon.com/cloudwatch/

### Application
- **Web UI**: http://localhost:8080
- **Swagger**: http://localhost:8080/swagger-ui.html
- **Health**: http://localhost:8080/actuator/health
- **H2 Console**: http://localhost:8080/h2-console

### Documentation
- **AWS Docs**: https://docs.aws.amazon.com/s3/
- **Spring Boot**: https://spring.io/projects/spring-boot
- **JWT**: https://jwt.io

---

## ✅ Pre-Flight Checklist

Before running with AWS profile:
- [ ] AWS credentials obtained
- [ ] Environment variables set
- [ ] Application built successfully
- [ ] S3 bucket accessible
- [ ] IAM permissions verified

---

## 🎓 Learning Resources

**10 Minutes** - Quick start
→ Read: AWS_INTEGRATION_COMPLETE.md (Quick Start section)

**30 Minutes** - Full understanding
→ Read: AWS_INTEGRATION_SUMMARY.md
→ Review: Modified source files

**1 Hour** - Expert level
→ Read: AWS_S3_SETUP_GUIDE.md
→ Review: SECURITY_ARCHITECTURE.md
→ Review: All configuration files

---

## 📞 Getting Help

**Setup Issues?**
→ AWS_INTEGRATION_COMPLETE.md → Troubleshooting

**Documentation?**
→ AWS_DOCUMENTATION_INDEX.md → Navigation

**API Reference?**
→ API_DOCUMENTATION.md → Complete reference

**Security Details?**
→ SECURITY_ARCHITECTURE.md → Implementation details

---

## 💡 Pro Tips

1. **Keep credentials in environment, not code**
   ```bash
   export AWS_ACCESS_KEY_ID=...
   # Don't commit to git!
   ```

2. **Use AWS CLI to verify bucket access**
   ```bash
   aws s3 ls --region us-east-1
   ```

3. **Check application logs for S3 operations**
   ```bash
   tail -f logs/aws-development.log
   ```

4. **Use Swagger UI for API testing**
   ```
   http://localhost:8080/swagger-ui.html
   ```

5. **Always test presigned URLs before deploying**
   ```bash
   # Use curl to test
   curl -X PUT <presigned-url> --data @testfile.txt
   ```

---

## 🚀 Ready to Go!

Your application is fully configured and ready to:
- ✅ Upload files to AWS S3
- ✅ Enforce encryption (AES-256)
- ✅ Validate credentials (JWT HMAC-SHA256)
- ✅ Verify file integrity (SHA-256)
- ✅ Prevent replay attacks
- ✅ Scale to production

**Start with**: AWS_INTEGRATION_COMPLETE.md

---

**Date**: December 15, 2025  
**Version**: 0.0.1-SNAPSHOT  
**Status**: ✅ READY

🎉 Enjoy secure cloud uploads! 🚀

