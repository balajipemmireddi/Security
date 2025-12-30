# Secure Direct-to-Cloud File Upload Application

## Overview

A production-grade secure file upload web application implementing direct-to-cloud uploads with JWT authentication, presigned URLs, integrity verification, and secure callback handling.

## Architecture

```
┌─────────────────┐         ┌──────────────────┐         ┌─────────────┐
│   Web Browser   │         │  Spring Boot     │         │   AWS S3    │
│   (JavaScript)  │◄───────►│  Backend API     │◄───────►│   Storage   │
│                 │         │  (Port 8080)     │         │             │
└─────────────────┘         └──────────────────┘         └─────────────┘
         ▲                            ▲                           ▲
         │                            │                           │
         └─ JWT Token Auth            └─ Session Token Mgmt       └─ Presigned URLs
         └─ Client-side SHA-256       └─ Upload Metadata Store
         └─ File Validation           └─ Integrity Verification
```

## Key Security Features

1. **JWT Authentication**: Stateless token-based authentication with access and refresh tokens
2. **Presigned URLs**: Time-limited (5 minutes) S3 upload credentials
3. **Direct S3 Upload**: Files bypass backend, uploaded directly to cloud storage
4. **Integrity Verification**: SHA-256 hashing on client and server sides
5. **Session Tokens**: Unique tokens per upload to prevent replay attacks
6. **Unauthorized Upload Prevention**: User and session ownership validation
7. **File Overwrite Protection**: Unique S3 keys with user ID and timestamp
8. **Malicious File Prevention**: MIME type and extension whitelist validation
9. **Callback Signature Verification**: HMAC-SHA256 for secure callbacks

## Project Structure

```
direct-upload/
├── src/
│   ├── main/
│   │   ├── java/com/cloud/direct/upload/
│   │   │   ├── controller/           # REST endpoints
│   │   │   ├── service/              # Business logic
│   │   │   ├── entity/               # JPA entities
│   │   │   ├── repository/           # Data access
│   │   │   ├── dto/                  # Request/response DTOs
│   │   │   ├── exception/            # Custom exceptions
│   │   │   ├── config/               # Configuration classes
│   │   │   └── DirectUploadApplication.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/
│   │           ├── index.html        # Frontend UI
│   │           ├── css/styles.css
│   │           └── js/
│   │               ├── auth.js       # Authentication logic
│   │               ├── upload.js     # Upload logic
│   │               └── crypto.js     # SHA-256 hashing
│   └── test/java/                    # Unit tests
├── compose.yaml                      # Docker Compose for local dev
├── Dockerfile                        # Container image
├── pom.xml                          # Maven dependencies
├── .env.example                     # Environment variables template
├── .gitignore
└── README.md

```

## Quick Start

### Prerequisites

- Java 21+
- Docker & Docker Compose
- Maven 3.9+
- AWS Account (or LocalStack for dev)

### Local Development

1. **Clone and setup**:
```bash
cd direct-upload
cp .env.example .env
```

2. **Configure .env for LocalStack (development)**:
```bash
# For local development with LocalStack
AWS_S3_ENDPOINT=http://localhost:4566
AWS_ACCESS_KEY_ID=test
AWS_SECRET_ACCESS_KEY=test
AWS_REGION=us-east-1
AWS_S3_BUCKET_NAME=direct-upload-bucket
```

3. **Start services**:
```bash
docker-compose up -d
```

4. **Wait for PostgreSQL to be ready**:
```bash
docker-compose ps
```

5. **Create S3 bucket locally** (if using LocalStack):
```bash
# Inside the localstack container
aws --endpoint-url=http://localhost:4566 s3 mb s3://direct-upload-bucket
```

6. **Start Spring Boot application**:
```bash
mvn spring-boot:run
```

7. **Access application**:
- Frontend: http://localhost:8080
- API Docs: http://localhost:8080/api/swagger-ui.html
- API Spec: http://localhost:8080/api/v3/api-docs

## API Documentation

### Authentication Endpoints

#### Register User
```
POST /api/auth/register
Content-Type: application/json

{
  "firstName": "John",
  "lastName": "Doe",
  "email": "user@example.com",
  "password": "SecurePass123!"
}

Response (201):
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "email": "user@example.com",
  "expiresIn": 900000
}
```

#### Login
```
POST /api/auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "SecurePass123!"
}

Response (200):
{
  "accessToken": "...",
  "refreshToken": "...",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "email": "user@example.com",
  "expiresIn": 900000
}
```

#### Refresh Token
```
POST /api/auth/refresh
Authorization: Bearer {refreshToken}

Response (200):
{
  "accessToken": "...",
  "refreshToken": "...",
  "userId": "...",
  "email": "...",
  "expiresIn": 900000
}
```

### File Upload Endpoints

#### Request Presigned URL
```
POST /api/uploads/request
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "fileName": "document.pdf",
  "contentType": "application/pdf",
  "fileSizeBytes": 1048576
}

Response (200):
{
  "presignedUrl": "https://s3.amazonaws.com/bucket/uploads/...",
  "sessionToken": "550e8400-e29b-41d4-a716-446655440000",
  "s3Key": "uploads/userId/timestamp/document.pdf",
  "expiryTime": "2024-12-14T10:15:00",
  "expiresInSeconds": 300,
  "uploadInstructions": "Upload file to presigned URL using PUT request..."
}
```

#### Complete Upload
```
POST /api/uploads/complete
Authorization: Bearer {accessToken}
Content-Type: application/json

{
  "sessionToken": "550e8400-e29b-41d4-a716-446655440000",
  "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
}

Response (200):
{
  "id": "file-id",
  "originalFileName": "document.pdf",
  "s3Key": "uploads/userId/timestamp/document.pdf",
  "fileSizeBytes": 1048576,
  "contentType": "application/pdf",
  "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
  "uploadStatus": "VERIFIED",
  "completedAt": "2024-12-14T10:15:30"
}
```

#### Get Upload History
```
GET /api/uploads/history
Authorization: Bearer {accessToken}

Response (200):
[
  {
    "id": "file-id",
    "originalFileName": "document.pdf",
    "s3Key": "uploads/userId/timestamp/document.pdf",
    "fileSizeBytes": 1048576,
    "contentType": "application/pdf",
    "sha256Hash": "...",
    "uploadStatus": "VERIFIED",
    "completedAt": "2024-12-14T10:15:30"
  }
]
```

## Database Schema

### Users Table
```sql
CREATE TABLE users (
  id UUID PRIMARY KEY,
  email VARCHAR(255) UNIQUE NOT NULL,
  first_name VARCHAR(255) NOT NULL,
  last_name VARCHAR(255) NOT NULL,
  password_hash VARCHAR(500) NOT NULL,
  is_active BOOLEAN DEFAULT true,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL
);
```

### File Metadata Table
```sql
CREATE TABLE file_metadata (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL REFERENCES users(id),
  original_file_name VARCHAR(500) NOT NULL,
  s3_key VARCHAR(500) NOT NULL UNIQUE,
  file_size_bytes BIGINT NOT NULL,
  content_type VARCHAR(100) NOT NULL,
  sha256_hash VARCHAR(64) NOT NULL,
  upload_status VARCHAR(20) DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL,
  completed_at TIMESTAMP,
  upload_error_message VARCHAR(500)
);
```

### Upload Sessions Table
```sql
CREATE TABLE upload_sessions (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL REFERENCES users(id),
  file_metadata_id UUID REFERENCES file_metadata(id),
  session_token VARCHAR(500) UNIQUE NOT NULL,
  presigned_url VARCHAR(2000) NOT NULL,
  expiry_time TIMESTAMP NOT NULL,
  is_used BOOLEAN DEFAULT false,
  is_valid BOOLEAN DEFAULT true,
  created_at TIMESTAMP NOT NULL,
  used_at TIMESTAMP,
  invalidation_reason VARCHAR(500)
);
```

### Audit Logs Table
```sql
CREATE TABLE audit_logs (
  id UUID PRIMARY KEY,
  user_id UUID REFERENCES users(id),
  action VARCHAR(100) NOT NULL,
  result VARCHAR(50),
  details VARCHAR(500) NOT NULL,
  ip_address VARCHAR(45),
  user_agent VARCHAR(500),
  timestamp TIMESTAMP NOT NULL
);
```

## Deployment to Production

### AWS EC2 Deployment

1. **Create EC2 Instance**:
```bash
aws ec2 run-instances \
  --image-id ami-0c55b159cbfafe1f0 \
  --instance-type t3.medium \
  --key-name your-key \
  --security-groups secure-upload-sg
```

2. **Install Docker**:
```bash
sudo yum update -y
sudo yum install docker -y
sudo usermod -aG docker ec2-user
```

3. **Setup environment**:
```bash
cd /app
cp .env.example .env
# Edit .env with production values
```

4. **Build and run**:
```bash
docker build -t direct-upload:latest .
docker run -d \
  --name direct-upload \
  --env-file .env \
  -p 80:8080 \
  -v /app/logs:/app/logs \
  direct-upload:latest
```

### Environment Configuration

**Production .env**:
```bash
# Database
DB_HOST=prod-db.example.com
DB_PORT=5432
DB_NAME=direct_upload
DB_USER=app_user
DB_PASSWORD=<strong-password>

# AWS S3
AWS_REGION=us-east-1
AWS_S3_BUCKET_NAME=prod-uploads-bucket
AWS_ACCESS_KEY_ID=<aws-key>
AWS_SECRET_ACCESS_KEY=<aws-secret>

# Security
JWT_SECRET=<generate-strong-secret>
CALLBACK_SECRET=<generate-strong-secret>

# CORS
CORS_ALLOWED_ORIGINS=https://yourdomain.com

# SSL/TLS
SERVER_SSL_ENABLED=true
SERVER_SSL_KEY_STORE=/app/keystore.p12
SERVER_SSL_KEY_STORE_PASSWORD=<password>
```

## Security Best Practices

1. **Environment Variables**: Never commit secrets; use .env files or AWS Secrets Manager
2. **HTTPS**: Enable SSL/TLS in production
3. **CORS**: Restrict to known origins only
4. **Rate Limiting**: Implement on authentication endpoints
5. **Input Validation**: Server-side validation of all inputs
6. **Logging**: Monitor all security events
7. **S3 Bucket Policies**: Restrict access to application IAM role
8. **Database**: Use encrypted connections, backup regularly
9. **Token Rotation**: Refresh tokens regularly
10. **Audit Trails**: Review logs for suspicious activity

## Monitoring & Logging

**Application Logs**: `/app/logs/application.log`

**Log Levels**:
- ERROR: System failures
- WARN: Security issues (invalid attempts, expired sessions)
- INFO: Authentication, uploads, completions
- DEBUG: Detailed operation flow

**Key Events to Monitor**:
- Failed login attempts
- Unauthorized upload attempts
- Hash mismatches
- Expired sessions
- Invalid tokens

## Testing

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify
```

### Manual Testing
1. Register new user
2. Login and get JWT token
3. Request presigned URL
4. Upload file to S3 directly
5. Complete upload with hash verification
6. View upload history

## Troubleshooting

### S3 Connection Issues
```bash
# Test connectivity
curl -I https://s3.amazonaws.com

# Check credentials
aws s3 ls --profile your-profile
```

### Database Connection
```bash
# Check PostgreSQL status
docker-compose logs postgres

# Test connection
psql -h localhost -U uploaduser -d direct_upload_db
```

### Token Validation
- Token expired: Use refresh token endpoint
- Invalid signature: Check JWT_SECRET matches
- Token not found: Ensure Authorization header format is "Bearer {token}"

## Performance Optimization

- **Connection Pooling**: Enabled by default (Hikari CP)
- **Database Indexes**: Created on user_id, s3_key, sha256_hash
- **Caching**: Spring Security caches authentication results
- **Compression**: GZIP compression enabled for responses

## License

Apache License 2.0

## Support

For issues and questions:
- Check logs: `/app/logs/application.log`
- Review API docs: `http://localhost:8080/api/swagger-ui.html`
- Audit trail: Query `audit_logs` table

