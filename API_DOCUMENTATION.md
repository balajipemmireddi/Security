# API Documentation - Secure Direct-to-Cloud File Upload

## Base URL
- **Development**: `http://localhost:8080`
- **Production**: `https://your-domain.com`
- **API Prefix**: `/api` (for auth), `/uploads` (for file operations)

## Authentication

### JWT Bearer Token
All authenticated endpoints require the `Authorization` header with Bearer token format:

```
Authorization: Bearer <jwt_token>
```

**Token Format**: `eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0...`

---

## Authentication Endpoints

### 1. User Registration

**Endpoint**: `POST /api/auth/register`

**Description**: Register a new user account

**Request Body**:
```json
{
  "email": "user@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "password": "SecurePassword123!"
}
```

**Response** (200 OK):
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "email": "user@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "createdAt": "2025-12-14T21:30:00Z",
  "message": "User registered successfully"
}
```

**Error Responses**:
- `400 Bad Request`: Invalid input data or email already exists
- `422 Unprocessable Entity`: Validation failed

**Validation Rules**:
- Email: Valid email format, unique
- First Name: 1-255 characters
- Last Name: 1-255 characters
- Password: Min 8 characters, must contain uppercase, lowercase, number, special char

**cURL Example**:
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "password": "SecurePass123!"
  }'
```

---

### 2. User Login

**Endpoint**: `POST /api/auth/login`

**Description**: Authenticate user and receive JWT tokens

**Request Body**:
```json
{
  "email": "user@example.com",
  "password": "SecurePassword123!"
}
```

**Response** (200 OK):
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "email": "user@example.com",
    "firstName": "John",
    "lastName": "Doe"
  }
}
```

**Error Responses**:
- `400 Bad Request`: Invalid credentials
- `401 Unauthorized`: User not found or password incorrect
- `403 Forbidden`: User account is inactive

**Token Expiry**:
- Access Token: 15 minutes (900 seconds)
- Refresh Token: 7 days (604800 seconds)

**cURL Example**:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "password": "SecurePass123!"
  }'
```

---

### 3. Refresh Token

**Endpoint**: `POST /api/auth/refresh`

**Description**: Get new access token using refresh token

**Request Body**:
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Response** (200 OK):
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

**Error Responses**:
- `401 Unauthorized`: Invalid or expired refresh token

---

## File Upload Endpoints

### 4. Request Presigned Upload URL

**Endpoint**: `POST /uploads/request`

**Authentication**: Required (Bearer Token)

**Description**: Request a pre-signed URL for direct S3 upload

**Request Body**:
```json
{
  "fileName": "document.pdf",
  "contentType": "application/pdf",
  "fileSizeBytes": 1048576
}
```

**Response** (200 OK):
```json
{
  "sessionToken": "a1b2c3d4-e5f6-7g8h-9i10-j11k12l13m14",
  "presignedUrl": "https://s3.us-east-1.amazonaws.com/direct-upload-bucket/uploads/user-id/document-1702584600000.pdf?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=...",
  "expiresIn": 300,
  "s3Key": "uploads/user-id/document-1702584600000.pdf",
  "uploadId": "550e8400-e29b-41d4-a716-446655440001"
}
```

**Field Descriptions**:
- `sessionToken`: Unique token for this upload session (use for completion)
- `presignedUrl`: Direct S3 upload URL (valid for 5 minutes)
- `expiresIn`: URL expiry time in seconds (300 = 5 minutes)
- `s3Key`: Object key in S3 bucket
- `uploadId`: File metadata ID for reference

**Error Responses**:
- `400 Bad Request`: Invalid file parameters (size, type, name)
- `401 Unauthorized`: Invalid or missing JWT token
- `403 Forbidden`: User account is inactive
- `413 Payload Too Large`: File size exceeds limit (100MB)

**Validation Rules**:
- fileName: 1-255 characters, no path separators
- contentType: Must be in whitelist (see configuration)
- fileSizeBytes: 1 to 104857600 bytes (100MB)

**Allowed MIME Types**:
- Images: `image/jpeg`, `image/png`, `image/gif`, `image/webp`
- Documents: `application/pdf`, `text/plain`
- Office: `application/msword`, `application/vnd.openxmlformats-officedocument.wordprocessingml.document`, `application/vnd.ms-excel`, `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`

**cURL Example**:
```bash
curl -X POST http://localhost:8080/uploads/request \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "fileName": "document.pdf",
    "contentType": "application/pdf",
    "fileSizeBytes": 1048576
  }'
```

**Next Step**: Upload file directly to S3 using the presignedUrl

---

### 5. Direct S3 File Upload

**Location**: Presigned URL from step 4

**Method**: `PUT` request to presigned URL

**Description**: Upload file directly to S3 (no backend involvement)

**Request**:
```bash
curl -X PUT "<presigned-url>" \
  -H "Content-Type: application/pdf" \
  --data-binary @document.pdf
```

**Response** (200 OK):
- Empty response body
- AWS S3 handles the upload

**Important Notes**:
- Upload must happen within 5 minutes of URL generation
- File content must match the contentType specified in request
- File must match the fileSizeBytes specified
- Each presigned URL can only be used once (sort of - AWS allows retries)

**Client-Side Calculation**:
Before upload, calculate SHA-256 hash of file:
```javascript
const fileHash = await calculateSha256(file);
// Save this hash for the completion step
```

---

### 6. Complete Upload & Verify Integrity

**Endpoint**: `POST /uploads/complete`

**Authentication**: Required (Bearer Token)

**Description**: Finalize upload and verify file integrity with SHA-256 hash

**Request Body**:
```json
{
  "sessionToken": "a1b2c3d4-e5f6-7g8h-9i10-j11k12l13m14",
  "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
}
```

**Response** (200 OK):
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "originalFileName": "document.pdf",
  "s3Key": "uploads/user-id/document-1702584600000.pdf",
  "fileSizeBytes": 1048576,
  "contentType": "application/pdf",
  "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
  "uploadStatus": "COMPLETED",
  "uploadedAt": "2025-12-14T21:32:00Z"
}
```

**Field Descriptions**:
- `id`: File metadata ID
- `uploadStatus`: Either "COMPLETED" or "FAILED"
- `sha256Hash`: SHA-256 hash of uploaded file
- `uploadedAt`: Timestamp of completion

**Error Responses**:
- `400 Bad Request`: Session token not found or expired
- `401 Unauthorized`: Invalid JWT token
- `422 Unprocessable Entity`: Hash mismatch (file integrity failed)
- `404 Not Found`: File metadata not found

**Hash Verification Process**:
1. Server retrieves file from S3 using s3Key
2. Recalculates SHA-256 hash of file
3. Compares with provided hash
4. If mismatch: Marks upload as FAILED and deletes file from S3
5. If match: Marks upload as COMPLETED

**cURL Example**:
```bash
curl -X POST http://localhost:8080/uploads/complete \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "sessionToken": "a1b2c3d4-e5f6-7g8h-9i10-j11k12l13m14",
    "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
  }'
```

---

### 7. Get Upload History

**Endpoint**: `GET /uploads/history`

**Authentication**: Required (Bearer Token)

**Description**: Retrieve list of all files uploaded by authenticated user

**Query Parameters**:
- `page` (optional): Page number (0-indexed), default: 0
- `size` (optional): Page size, default: 10
- `status` (optional): Filter by status (PENDING, COMPLETED, FAILED)

**Response** (200 OK):
```json
{
  "content": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440001",
      "originalFileName": "document.pdf",
      "s3Key": "uploads/user-id/document-1702584600000.pdf",
      "fileSizeBytes": 1048576,
      "contentType": "application/pdf",
      "uploadStatus": "COMPLETED",
      "uploadedAt": "2025-12-14T21:32:00Z"
    },
    {
      "id": "550e8400-e29b-41d4-a716-446655440002",
      "originalFileName": "image.png",
      "s3Key": "uploads/user-id/image-1702584700000.png",
      "fileSizeBytes": 2097152,
      "contentType": "image/png",
      "uploadStatus": "COMPLETED",
      "uploadedAt": "2025-12-14T21:35:00Z"
    }
  ],
  "totalElements": 25,
  "totalPages": 3,
  "currentPage": 0,
  "pageSize": 10
}
```

**Error Responses**:
- `401 Unauthorized`: Invalid JWT token
- `403 Forbidden`: User account is inactive

**cURL Example**:
```bash
# Get all uploads for user (first page)
curl -X GET "http://localhost:8080/uploads/history" \
  -H "Authorization: Bearer <your-jwt-token>"

# Get second page with 20 items per page
curl -X GET "http://localhost:8080/uploads/history?page=1&size=20" \
  -H "Authorization: Bearer <your-jwt-token>"

# Filter by completed uploads
curl -X GET "http://localhost:8080/uploads/history?status=COMPLETED" \
  -H "Authorization: Bearer <your-jwt-token>"
```

---

## Complete Upload Flow Example

### Step 1: Register User
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "firstName": "John",
    "lastName": "Doe",
    "password": "SecurePass123!"
  }'
```

### Step 2: Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "password": "SecurePass123!"
  }'
# Response includes accessToken
```

### Step 3: Request Presigned URL
```bash
curl -X POST http://localhost:8080/uploads/request \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{
    "fileName": "document.pdf",
    "contentType": "application/pdf",
    "fileSizeBytes": 1048576
  }'
# Response includes presignedUrl and sessionToken
```

### Step 4: Upload File to S3
```bash
curl -X PUT "<presignedUrl>" \
  -H "Content-Type: application/pdf" \
  --data-binary @document.pdf
```

### Step 5: Calculate Hash (Client-side)
```javascript
const file = document.getElementById('fileInput').files[0];
const hash = await calculateSha256(file);
console.log('File hash:', hash);
```

### Step 6: Complete Upload
```bash
curl -X POST http://localhost:8080/uploads/complete \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{
    "sessionToken": "a1b2c3d4-e5f6-7g8h-9i10-j11k12l13m14",
    "sha256Hash": "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
  }'
```

---

## Error Handling

### Standard Error Response Format
```json
{
  "timestamp": "2025-12-14T21:32:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "File size exceeds maximum allowed size of 104857600 bytes",
  "path": "/uploads/request"
}
```

### Common HTTP Status Codes
- `200 OK`: Request successful
- `201 Created`: Resource created
- `400 Bad Request`: Invalid input data
- `401 Unauthorized`: Missing or invalid JWT token
- `403 Forbidden`: Access denied (e.g., inactive user)
- `404 Not Found`: Resource not found
- `409 Conflict`: Resource already exists
- `413 Payload Too Large`: File too large
- `422 Unprocessable Entity`: Validation error
- `500 Internal Server Error`: Server error

---

## Rate Limiting

- **Default**: 100 requests per minute per user
- **Upload endpoint**: 10 uploads per minute per user
- **Login attempts**: 5 per minute per IP address

Headers in response:
```
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1702584660
```

---

## Swagger UI

Interactive API documentation available at:
- **Development**: http://localhost:8080/swagger-ui.html
- **API Schema**: http://localhost:8080/v3/api-docs

Try out endpoints directly in the browser with pre-built request templates.

---

## Testing the API

### Using Postman
1. Import OpenAPI spec: `http://localhost:8080/v3/api-docs`
2. Create environment with variable `base_url = http://localhost:8080`
3. Use `{{base_url}}/api/auth/login` in requests

### Using JavaScript Fetch
```javascript
// Register
fetch('http://localhost:8080/api/auth/register', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({
    email: 'user@example.com',
    firstName: 'John',
    lastName: 'Doe',
    password: 'SecurePass123!'
  })
})

// Login
fetch('http://localhost:8080/api/auth/login', {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({
    email: 'user@example.com',
    password: 'SecurePass123!'
  })
})
.then(r => r.json())
.then(data => {
  const token = data.accessToken;
  // Use token for authenticated requests
})
```

---

**Last Updated**: December 14, 2025  
**API Version**: 1.0.0

