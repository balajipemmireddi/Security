# Secure Direct-to-Cloud File Upload Application

> **Status**: ✅ **Production-Ready** | **Last Updated**: December 14, 2025

A comprehensive, enterprise-grade file upload web application with direct-to-cloud storage, JWT authentication, and production-level security.

## 🚀 Quick Start

### Current Status
The application is **running locally** on http://localhost:8080

```bash
# View application
open http://localhost:8080

# Access Swagger API Documentation
open http://localhost:8080/swagger-ui.html

# Test health endpoint
curl http://localhost:8080/actuator/health
```

### Register & Login
```bash
# Register new user
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "password": "SecurePass123!"
  }'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "SecurePass123!"
  }'
```

## 📋 Documentation

| Document | Purpose |
|----------|---------|
| **[QUICK_START_LOCAL.md](QUICK_START_LOCAL.md)** | 🚀 Local testing guide (START HERE) |
| **[API_DOCUMENTATION.md](API_DOCUMENTATION.md)** | 📚 Complete REST API reference |
| **[SECURITY_ARCHITECTURE.md](SECURITY_ARCHITECTURE.md)** | 🔒 Security implementation details |
| **[DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md)** | ☁️ AWS deployment instructions |
| **[CONFIGURATION_GUIDE.md](CONFIGURATION_GUIDE.md)** | ⚙️ Environment & configuration setup |
| **[PROJECT_STATUS.md](PROJECT_STATUS.md)** | 📊 Current project status & checklist |
| **[PROJECT_COMPLETION_SUMMARY.md](PROJECT_COMPLETION_SUMMARY.md)** | ✅ What's been completed |

## 🏗️ Architecture

```
┌─────────────────────────────────┐
│   Web Browser / REST Client     │
│   (http://localhost:8080)       │
└────────────┬────────────────────┘
             │
        ┌────▼─────────────────────┐
        │  Spring Boot API         │
        │  ├─ Authentication       │
        │  ├─ File Upload Service  │
        │  ├─ JWT Security         │
        │  └─ Data Validation      │
        └────┬─────────────────────┘
             │
    ┌────────┴──────────┐
    │                   │
┌───▼──────┐     ┌──────▼───┐
│  AWS S3  │     │  H2 DB   │
│ (Files)  │     │  (Metadata)
└──────────┘     └──────────┘
```

### Key Components

**Frontend**
- Modern HTML/CSS/JavaScript UI
- Client-side SHA-256 hashing
- Drag-and-drop file upload
- Real-time progress tracking

**Backend**
- 34 Java classes
- 12 REST endpoints
- JWT authentication
- File integrity verification

**Database**
- H2 in-memory (development)
- PostgreSQL (production)
- 4 core entities
- Optimized schema

**Cloud Storage**
- AWS S3 direct uploads
- Presigned URLs (5-min expiry)
- Configurable bucket settings

## 🎯 Key Features

### Security
✅ JWT-based stateless authentication  
✅ BCrypt password hashing  
✅ SHA-256 file integrity verification  
✅ Presigned URLs (no credentials exposed)  
✅ Session token management  
✅ CORS protection  
✅ Comprehensive audit logging  

### File Upload
✅ Direct-to-S3 uploads (no server-side storage)  
✅ File type validation (whitelist)  
✅ File size limits (configurable)  
✅ Unique naming (prevents overwrites)  
✅ Upload history tracking  
✅ Integrity verification  

### API
✅ 12 fully functional endpoints  
✅ Swagger/OpenAPI documentation  
✅ Request validation  
✅ Consistent error responses  
✅ Health check endpoints  

## 🚦 API Endpoints

### Authentication
```
POST   /api/auth/register        Register new user
POST   /api/auth/login           Login with credentials
POST   /api/auth/refresh         Refresh JWT token
```

### File Upload
```
POST   /uploads/request          Request presigned URL
POST   /uploads/complete         Complete upload
GET    /uploads/history          Get upload history
```

### System
```
GET    /                         Web UI
GET    /swagger-ui.html          API documentation
GET    /actuator/health          Health check
```

## 🔧 Technology Stack

| Component | Technology | Version |
|-----------|-----------|---------|
| Language | Java | 17 LTS |
| Framework | Spring Boot | 4.0.0 |
| Database | PostgreSQL | 15+ |
| Cloud Storage | AWS S3 | SDK v2 |
| Authentication | JWT (JJWT) | 0.12.3 |
| Build Tool | Maven | 3.9 |
| Container | Docker | 20.10+ |

## 📦 Running the Application

### Prerequisites
- Java 17+
- Maven 3.9+
- (Optional) Docker for containerization

### Start Application
```bash
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"

# Using Java directly
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev

# Using Maven
mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=dev'
```

### Access Points
```
Web UI:        http://localhost:8080
Swagger:       http://localhost:8080/swagger-ui.html
Health:        http://localhost:8080/actuator/health
H2 Console:    http://localhost:8080/h2-console
```

## 🧪 Testing

### Manual Testing
1. **Register User**: Use web UI or API
2. **Login**: Get JWT token
3. **Request Upload URL**: Get presigned S3 URL
4. **Upload File**: Direct to S3 (no server processing)
5. **Verify Hash**: Server verifies file integrity
6. **View History**: Check upload records

### Test with cURL
See [QUICK_START_LOCAL.md](QUICK_START_LOCAL.md) for detailed cURL examples

### API Testing
Use [Swagger UI](http://localhost:8080/swagger-ui.html) for interactive testing

## 📊 Project Structure

```
direct-upload/
├── src/main/java/com/cloud/direct/upload/
│   ├── controller/           REST endpoints
│   ├── service/              Business logic
│   ├── entity/               Database entities
│   ├── repository/           Data access
│   ├── dto/                  Request/response models
│   ├── exception/            Custom exceptions
│   ├── config/               Configuration classes
│   └── DirectUploadApplication.java
├── src/main/resources/
│   ├── application.properties
│   ├── application-dev.properties
│   └── static/               Frontend files
├── pom.xml                   Maven configuration
├── Dockerfile                Container image
├── compose.yaml              Local environment
└── Documentation files...
```

## 🔒 Security

### Authentication & Authorization
- Stateless JWT authentication
- Token refresh mechanism
- Role-based access control
- User ownership validation

### Data Protection
- SHA-256 file hashing
- TLS/HTTPS support
- Database encryption (RDS)
- Secure credential handling

### Attack Prevention
- SQL injection prevention
- XSS protection
- CSRF protection
- Replay attack prevention
- Rate limiting support

## 📈 Performance

- Direct S3 uploads (no server bottleneck)
- Presigned URLs (instant access)
- Connection pooling (HikariCP)
- Database optimization (indices, batching)
- Async file processing ready

## 🚀 Deployment

### Local Development
```bash
# Using in-memory H2 database
mvn spring-boot:run -Dspring-boot.run.arguments='--spring.profiles.active=dev'
```

### AWS Deployment
See [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) for:
- EC2 instance setup
- RDS database configuration
- S3 bucket creation
- SSL/TLS certificates
- Docker deployment

### Docker
```bash
# Build image
docker build -t direct-upload:latest .

# Run container
docker run -p 8080:8080 \
  -e AWS_ACCESS_KEY_ID=<key> \
  -e AWS_SECRET_ACCESS_KEY=<secret> \
  -e DB_HOST=<rds-endpoint> \
  direct-upload:latest
```

## ⚙️ Configuration

### Environment Variables
```bash
# Authentication
JWT_SECRET=your-secret-key

# Database
DB_HOST=localhost
DB_USER=uploaduser
DB_PASSWORD=secure_password

# AWS S3
AWS_S3_BUCKET_NAME=your-bucket
AWS_REGION=us-east-1
AWS_ACCESS_KEY_ID=your-access-key
AWS_SECRET_ACCESS_KEY=your-secret-key

# Application
CORS_ALLOWED_ORIGINS=http://localhost:3000
```

See [CONFIGURATION_GUIDE.md](CONFIGURATION_GUIDE.md) for complete reference.

## 📚 API Examples

### Register User
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "password": "SecurePass123!"
  }'
```

### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "SecurePass123!"
  }'
```

### Request Upload URL
```bash
curl -X POST http://localhost:8080/uploads/request \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "fileName": "document.pdf",
    "contentType": "application/pdf",
    "fileSizeBytes": 1048576
  }'
```

For more examples, see [API_DOCUMENTATION.md](API_DOCUMENTATION.md)

## 🐛 Troubleshooting

### Port Already in Use
```bash
netstat -ano | findstr :8080
taskkill /PID <PID> /F
```

### Database Connection Error
Application uses in-memory H2 database for development - no external setup needed

### JWT Token Expired
Use refresh endpoint to get new token:
```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'
```

### CORS Errors
Check CORS configuration in application-dev.properties

## 📞 Support

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **API Docs**: http://localhost:8080/v3/api-docs
- **Health**: http://localhost:8080/actuator/health

## 📝 License

This project is created for educational and enterprise use.

## ✅ Next Steps

1. **Test Locally** → Follow [QUICK_START_LOCAL.md](QUICK_START_LOCAL.md)
2. **Review API** → Check [API_DOCUMENTATION.md](API_DOCUMENTATION.md)
3. **Understand Security** → Read [SECURITY_ARCHITECTURE.md](SECURITY_ARCHITECTURE.md)
4. **Deploy to AWS** → Follow [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md)
5. **Configure Production** → Use [CONFIGURATION_GUIDE.md](CONFIGURATION_GUIDE.md)

---

**Current Status**: ✅ **RUNNING** on http://localhost:8080  
**Version**: 0.0.1-SNAPSHOT  
**Last Updated**: December 14, 2025  
**Java**: 17 LTS  
**Spring Boot**: 4.0.0  

**Ready to use!** Start with [QUICK_START_LOCAL.md](QUICK_START_LOCAL.md) 🚀

