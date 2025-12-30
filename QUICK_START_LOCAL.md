# Quick Start Guide - Local Testing

## ✅ Application Status

**Status**: 🚀 **RUNNING SUCCESSFULLY**

The Secure Direct-to-Cloud File Upload application is now running locally on **http://localhost:8080**

### Running Process
- **PID**: 27088
- **Port**: 8080
- **Database**: H2 (in-memory)
- **Profile**: dev

---

## 📚 Access Points

| Service | URL | Purpose |
|---------|-----|---------|
| **Web UI** | http://localhost:8080 | Main application interface |
| **Swagger UI** | http://localhost:8080/swagger-ui.html | Interactive API documentation |
| **API Docs** | http://localhost:8080/v3/api-docs | OpenAPI specification (JSON) |
| **Health Check** | http://localhost:8080/actuator/health | Application health status |
| **H2 Console** | http://localhost:8080/h2-console | Database browser (optional) |

---

## 🧪 Testing the Application

### Step 1: Register a User

Open your browser or use curl:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "firstName": "Test",
    "lastName": "User",
    "password": "TestPass123!"
  }'
```

**Expected Response**:
```json
{
  "id": "uuid-here",
  "email": "testuser@example.com",
  "firstName": "Test",
  "lastName": "User",
  "createdAt": "2025-12-14T21:40:00Z",
  "message": "User registered successfully"
}
```

### Step 2: Login and Get JWT Token

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "TestPass123!"
  }'
```

**Expected Response**:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "uuid-here",
    "email": "testuser@example.com",
    "firstName": "Test",
    "lastName": "User"
  }
}
```

**⚠️ IMPORTANT**: Save the `accessToken` value - you'll need it for the next step!

### Step 3: Request a Presigned Upload URL

Replace `YOUR_ACCESS_TOKEN` with the token from Step 2:

```bash
curl -X POST http://localhost:8080/uploads/request \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "fileName": "test-document.pdf",
    "contentType": "application/pdf",
    "fileSizeBytes": 1048576
  }'
```

**Expected Response**:
```json
{
  "sessionToken": "uuid-session-token",
  "presignedUrl": "http://localhost:8080/upload-url-here",
  "expiresIn": 300,
  "s3Key": "uploads/user-id/test-document-1702584600000.pdf",
  "uploadId": "uuid-file-id"
}
```

**⚠️ IMPORTANT**: Save both `sessionToken` and `uploadId` for the next step!

### Step 4: View Available Endpoints

Visit **http://localhost:8080/swagger-ui.html** in your browser to see all available endpoints with interactive testing interface.

---

## 🛠️ Development Notes

### H2 Database Browser
To inspect the database:
1. Go to http://localhost:8080/h2-console
2. Connection URL: `jdbc:h2:mem:direct_upload_dev`
3. Username: `sa`
4. Password: (leave blank)

### View Application Logs
```bash
# Logs are written to: logs/development.log
Get-Content -Path "logs/development.log" -Tail 50
```

### Stop the Application
```bash
# Kill process on port 8080
taskkill /PID 27088 /F
```

### Restart the Application
```bash
cd "C:\Users\balaj\Documents\Major project\Code\direct-upload"
java -jar target/direct-upload-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

---

## 📋 Testing Checklist

- [ ] User Registration works
  - [ ] Valid credentials accepted
  - [ ] Duplicate email rejected
  - [ ] Password validation enforced

- [ ] User Login works
  - [ ] Correct credentials return JWT token
  - [ ] Invalid credentials rejected
  - [ ] Token has correct expiry (15 min)

- [ ] JWT Authentication works
  - [ ] Protected endpoints require token
  - [ ] Invalid token rejected
  - [ ] Token refresh works

- [ ] Upload URL Request works
  - [ ] File validation enforced
  - [ ] MIME type validation works
  - [ ] File size validation works
  - [ ] Presigned URL generated correctly
  - [ ] URL expires after 5 minutes

- [ ] File Upload works
  - [ ] File can be uploaded to S3
  - [ ] Upload metadata stored
  - [ ] Integrity verification works
  - [ ] Hash mismatch detected

- [ ] Upload History works
  - [ ] User sees only their uploads
  - [ ] Pagination works
  - [ ] Status filtering works

---

## 🔒 Security Notes

### Development Credentials
- **JWT Secret**: `dev-secret-key-for-local-testing-only-not-production`
- **Callback Secret**: `dev-callback-secret-key`
- **Database User**: `sa` (H2 default)
- **CORS Origins**: localhost:3000, localhost:5173, localhost:8080

### Important ⚠️
- **DO NOT USE** development credentials in production
- Generate strong random keys using:
  ```bash
  openssl rand -base64 32
  ```
- Set environment variables for production secrets
- Use HTTPS for all production deployments

---

## 🐛 Troubleshooting

### Issue: Port 8080 already in use
```bash
# Find process using port 8080
netstat -ano | findstr :8080

# Kill the process
taskkill /PID <PID> /F
```

### Issue: Database connection error
- Application uses in-memory H2 database
- Database is created automatically on startup
- No external database needed for dev

### Issue: JWT token expired
- Access token expires after 15 minutes
- Use refresh endpoint to get new token:
  ```bash
  curl -X POST http://localhost:8080/api/auth/refresh \
    -H "Content-Type: application/json" \
    -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'
  ```

### Issue: CORS errors in browser
- CORS is configured for localhost origins
- Check browser console for Origin header
- Ensure you're using allowed origin

---

## 📞 Support Resources

**API Documentation**: http://localhost:8080/swagger-ui.html  
**Architecture Diagram**: See README.md  
**Security Details**: SECURITY_ARCHITECTURE.md  
**Deployment Guide**: DEPLOYMENT_GUIDE.md  
**Configuration Guide**: CONFIGURATION_GUIDE.md  

---

## 📊 Architecture

```
┌─────────────────────────────────┐
│  Browser / REST Client          │
│  http://localhost:8080          │
└────────────┬────────────────────┘
             │ HTTPS / HTTP
┌────────────▼────────────────────┐
│  Spring Boot Application        │
│  Port: 8080                     │
│  Profile: dev                   │
│  User: admin / Guest (JWT)      │
└────────────┬────────────────────┘
             │
┌────────────▼────────────────────┐
│  H2 In-Memory Database          │
│  Tables: users, uploads, etc.   │
└─────────────────────────────────┘
```

---

## 🎯 Next Steps

1. **Test the API**: Use Swagger UI at http://localhost:8080/swagger-ui.html
2. **Frontend Testing**: Open http://localhost:8080 in browser
3. **Integration Testing**: Build automated test suite
4. **Load Testing**: Use JMeter or similar tool
5. **AWS Deployment**: Follow DEPLOYMENT_GUIDE.md

---

**Application Version**: 0.0.1-SNAPSHOT  
**Java Version**: 17  
**Spring Boot Version**: 4.0.0  
**Last Updated**: December 14, 2025  
**Status**: ✅ Ready for Local Testing

