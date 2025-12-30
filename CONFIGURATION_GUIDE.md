# Configuration Guide - Secure Direct-to-Cloud File Upload

**Purpose**: Complete reference for all configuration options and environment setup

---

## 1. Environment Variables

### 1.1 Database Configuration

```bash
# PostgreSQL Connection
DB_HOST=localhost                    # Database hostname/IP
DB_PORT=5432                        # PostgreSQL port
DB_NAME=direct_upload_db            # Database name
DB_USER=uploaduser                  # Database user
DB_PASSWORD=secure_password_123     # Database password

# DDL Auto Strategy
# Options: validate, update, create, create-drop
HIBERNATE_DDL_AUTO=validate         # Production: validate
```

**Connection Pool Tuning**:
```bash
# HikariCP Configuration (in application.properties)
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=2
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
```

### 1.2 JWT Configuration

```bash
# JWT Secret (CRITICAL - Generate strong random key)
JWT_SECRET=your-super-secret-key-change-this-in-production-env

# Token Expiration Times (in milliseconds)
JWT_EXPIRATION_MS=900000           # Access token: 15 minutes
JWT_REFRESH_EXPIRATION_MS=604800000 # Refresh token: 7 days
```

**Generate Strong JWT Secret**:
```bash
# OpenSSL method
openssl rand -base64 32

# Java method
java -jar /path/to/spring-boot-app.jar --generate-secret

# Output example: "k8vL2mPqR9sT4uWxYz1aB3cD5eF6gH7i"
```

**Recommended Minimum Length**: 32 characters (256 bits)

### 1.3 AWS Configuration

```bash
# AWS Credentials (Use IAM role in production)
AWS_ACCESS_KEY_ID=AKIAIOSFODNN7EXAMPLE
AWS_SECRET_ACCESS_KEY=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY

# AWS Region
AWS_REGION=us-east-1               # AWS region for S3 and RDS

# S3 Bucket Configuration
AWS_S3_BUCKET_NAME=direct-upload-bucket
AWS_S3_ENDPOINT=                    # Empty for AWS, set for LocalStack
AWS_S3_PRESIGNED_URL_EXPIRY_MINUTES=5

# S3 Maximum File Size
AWS_S3_MAX_FILE_SIZE_BYTES=104857600 # 100MB in bytes
```

**Environment Variable Priority**:
1. Environment variables (highest priority)
2. System properties
3. application.properties (lowest priority)

### 1.4 Security Configuration

```bash
# Callback Signature Secret
CALLBACK_SECRET=your-callback-secret-key

# CORS Configuration
CORS_ALLOWED_ORIGINS=http://localhost:3000,https://your-domain.com
CORS_ALLOWED_METHODS=GET,POST,PUT,DELETE,OPTIONS
CORS_ALLOWED_HEADERS=Content-Type,Authorization
CORS_MAX_AGE=3600

# Security Headers
HSTS_MAX_AGE=31536000              # 1 year
X_FRAME_OPTIONS=DENY
X_CONTENT_TYPE_OPTIONS=nosniff
```

### 1.5 File Upload Configuration

```bash
# Allowed MIME Types (comma-separated)
ALLOWED_MIME_TYPES=image/jpeg,image/png,image/gif,image/webp,application/pdf,text/plain,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet

# Allowed File Extensions (comma-separated)
ALLOWED_EXTENSIONS=jpg,jpeg,png,gif,webp,pdf,txt,doc,docx,xls,xlsx

# Maximum File Size (in bytes)
MAX_FILE_SIZE_BYTES=104857600      # 100MB
```

### 1.6 Logging Configuration

```bash
# Root Log Level (TRACE, DEBUG, INFO, WARN, ERROR, FATAL)
LOG_LEVEL_ROOT=INFO

# Application Log Level
LOG_LEVEL_APP=DEBUG

# Spring Framework Log Level
LOG_LEVEL_SPRING=INFO

# Spring Security Log Level
LOG_LEVEL_SECURITY=DEBUG

# Log File Configuration
LOGGING_FILE_NAME=/var/log/direct-upload/app.log
LOGGING_FILE_MAX_SIZE=10MB
LOGGING_FILE_MAX_HISTORY=10
```

---

## 2. Application Properties File

### 2.1 Database Configuration

```properties
# Database connection
spring.datasource.url=jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:direct_upload_db}
spring.datasource.username=${DB_USER:uploaduser}
spring.datasource.password=${DB_PASSWORD:secure_password_123}
spring.datasource.driver-class-name=org.postgresql.Driver

# Connection Pool (HikariCP)
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=2
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000

# JPA/Hibernate Configuration
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.jdbc.batch_size=10
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
```

### 2.2 JWT Configuration

```properties
# JWT Security
app.jwt.secret=${JWT_SECRET:your-super-secret-key-change-this-in-production-env}
app.jwt.expiration-ms=900000
app.jwt.refresh-expiration-ms=604800000
```

### 2.3 CORS Configuration

```properties
# CORS Settings
app.cors.allowed-origins=${CORS_ALLOWED_ORIGINS:http://localhost:8080,http://localhost:3000}
app.cors.allowed-methods=GET,POST,PUT,DELETE,OPTIONS
app.cors.allowed-headers=Content-Type,Authorization
app.cors.max-age=3600
```

### 2.4 AWS S3 Configuration

```properties
# AWS S3
aws.s3.bucket-name=${AWS_S3_BUCKET_NAME:direct-upload-bucket}
aws.s3.region=${AWS_REGION:us-east-1}
aws.s3.endpoint=${AWS_S3_ENDPOINT:}
aws.s3.access-key=${AWS_ACCESS_KEY_ID:}
aws.s3.secret-key=${AWS_SECRET_ACCESS_KEY:}
aws.s3.presigned-url-expiry-minutes=5
aws.s3.max-file-size-bytes=104857600
```

### 2.5 File Upload Configuration

```properties
# File Upload
app.upload.allowed-mime-types=${ALLOWED_MIME_TYPES:image/jpeg,image/png,image/gif,image/webp,application/pdf,text/plain,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet}
app.upload.max-file-size-bytes=${MAX_FILE_SIZE_BYTES:104857600}
app.upload.allowed-extensions=${ALLOWED_EXTENSIONS:jpg,jpeg,png,gif,webp,pdf,txt,doc,docx,xls,xlsx}
```

### 2.6 Security Configuration

```properties
# Security
app.security.callback-secret=${CALLBACK_SECRET:your-callback-signature-secret-change-in-prod}
app.security.request-signature-validity-seconds=300
```

### 2.7 Logging Configuration

```properties
# Logging
logging.level.root=${LOG_LEVEL_ROOT:INFO}
logging.level.com.cloud.direct.upload=${LOG_LEVEL_APP:DEBUG}
logging.level.org.springframework.web=${LOG_LEVEL_SPRING:INFO}
logging.level.org.springframework.security=${LOG_LEVEL_SECURITY:INFO}
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - %msg%n
logging.pattern.file=%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n
logging.file.name=${LOGGING_FILE_NAME:logs/application.log}
logging.file.max-size=${LOGGING_FILE_MAX_SIZE:10MB}
logging.file.max-history=${LOGGING_FILE_MAX_HISTORY:10}
```

### 2.8 Server Configuration

```properties
# Server
server.port=8080
server.servlet.context-path=/
server.servlet.session.timeout=30m
server.compression.enabled=true
server.compression.min-response-size=1024

# SSL/TLS (if needed)
#server.ssl.key-store=classpath:keystore.p12
#server.ssl.key-store-password=password
#server.ssl.key-store-type=PKCS12
#server.ssl.key-alias=tomcat
```

### 2.9 Spring Boot Configuration

```properties
# Spring Boot
spring.application.name=direct-upload
spring.profiles.active=prod

# Actuator
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=when-authorized
```

---

## 3. Environment-Specific Configurations

### 3.1 Local Development (.env.local)

```bash
# Local PostgreSQL (Docker)
DB_HOST=localhost
DB_PORT=5432
DB_NAME=direct_upload_db
DB_USER=uploaduser
DB_PASSWORD=uploaduser

# LocalStack S3
AWS_S3_BUCKET_NAME=direct-upload-bucket
AWS_REGION=us-east-1
AWS_S3_ENDPOINT=http://localhost:4566
AWS_ACCESS_KEY_ID=test
AWS_SECRET_ACCESS_KEY=test

# JWT
JWT_SECRET=local-development-secret-key-not-for-production

# CORS - Allow localhost ports
CORS_ALLOWED_ORIGINS=http://localhost:8080,http://localhost:3000,http://localhost:5173

# Logging
LOG_LEVEL_APP=DEBUG
LOG_LEVEL_SECURITY=DEBUG
```

### 3.2 Staging (.env.staging)

```bash
# Staging PostgreSQL
DB_HOST=staging-db.c9akciq32.us-east-1.rds.amazonaws.com
DB_PORT=5432
DB_NAME=direct_upload_db_staging
DB_USER=staging_user
DB_PASSWORD=$(aws secretsmanager get-secret-value --secret-id staging/db-password)

# Staging S3
AWS_S3_BUCKET_NAME=direct-upload-bucket-staging
AWS_REGION=us-east-1
AWS_S3_ENDPOINT=

# JWT
JWT_SECRET=$(aws secretsmanager get-secret-value --secret-id staging/jwt-secret)

# CORS
CORS_ALLOWED_ORIGINS=https://staging.your-domain.com

# Logging
LOG_LEVEL_APP=INFO
```

### 3.3 Production (.env.prod)

```bash
# Production PostgreSQL (RDS)
DB_HOST=prod-db.c9akciq32.us-east-1.rds.amazonaws.com
DB_PORT=5432
DB_NAME=direct_upload_db
DB_USER=$(aws secretsmanager get-secret-value --secret-id prod/db-user)
DB_PASSWORD=$(aws secretsmanager get-secret-value --secret-id prod/db-password)

# Production S3
AWS_S3_BUCKET_NAME=direct-upload-bucket-prod
AWS_REGION=us-east-1
AWS_S3_ENDPOINT=

# Credentials from IAM role (no keys in env)
# AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY should NOT be set
# Instead, use EC2 IAM role

# JWT
JWT_SECRET=$(aws secretsmanager get-secret-value --secret-id prod/jwt-secret)

# CORS
CORS_ALLOWED_ORIGINS=https://your-domain.com,https://www.your-domain.com

# Logging
LOG_LEVEL_APP=WARN
LOG_LEVEL_ROOT=WARN
```

---

## 4. Docker Configuration

### 4.1 Docker Compose (Local Development)

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    container_name: direct-upload-postgres
    environment:
      POSTGRES_DB: direct_upload_db
      POSTGRES_USER: uploaduser
      POSTGRES_PASSWORD: uploaduser
    ports:
      - "5432:5432"
    volumes:
      - postgres_data:/var/lib/postgresql/data
    networks:
      - app-network
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U uploaduser"]
      interval: 10s
      timeout: 5s
      retries: 5

  localstack:
    image: localstack/localstack:latest
    container_name: direct-upload-localstack
    ports:
      - "4566:4566"
    environment:
      SERVICES: s3
      DEBUG: 1
      DATA_DIR: /tmp/localstack/data
      DOCKER_HOST: unix:///var/run/docker.sock
    volumes:
      - "${TMPDIR:-.}/localstack:/tmp/localstack"
      - "/var/run/docker.sock:/var/run/docker.sock"
    networks:
      - app-network
    healthcheck:
      test: ["CMD", "awslocal", "s3", "ls"]
      interval: 10s
      timeout: 5s
      retries: 5

  app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: direct-upload-app
    ports:
      - "8080:8080"
    environment:
      DB_HOST: postgres
      DB_PORT: 5432
      DB_NAME: direct_upload_db
      DB_USER: uploaduser
      DB_PASSWORD: uploaduser
      AWS_S3_BUCKET_NAME: direct-upload-bucket
      AWS_REGION: us-east-1
      AWS_S3_ENDPOINT: http://localstack:4566
      AWS_ACCESS_KEY_ID: test
      AWS_SECRET_ACCESS_KEY: test
      JWT_SECRET: local-development-secret-key
      CORS_ALLOWED_ORIGINS: http://localhost:3000,http://localhost:8080
    depends_on:
      postgres:
        condition: service_healthy
      localstack:
        condition: service_healthy
    networks:
      - app-network
    volumes:
      - ./target:/app/target

volumes:
  postgres_data:

networks:
  app-network:
    driver: bridge
```

### 4.2 Dockerfile (.javabase)

```dockerfile
# Multi-stage build
# Stage 1: Build
FROM maven:3.9-eclipse-temurin-17 as builder

WORKDIR /app
COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

# Stage 2: Runtime
FROM eclipse-temurin:17-jre-alpine

RUN addgroup -g 1000 appuser && adduser -D -u 1000 -G appuser appuser

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar
RUN mkdir -p /app/logs && chown -R appuser:appuser /app

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
  CMD java -cp app.jar org.springframework.boot.loader.JarLauncher \
  org.springframework.boot.actuate.health.HealthEndpoint

ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
```

---

## 5. System Requirements

### 5.1 Development Environment

```
Operating System: Windows, macOS, or Linux
Java Version: 17+ (OpenJDK or Oracle JDK)
Maven Version: 3.8+
Docker: 20.10+ with Docker Compose
PostgreSQL: 12+ (via Docker)
RAM: 4GB minimum
Disk Space: 2GB minimum
```

**Verification**:
```bash
java -version          # Should show Java 17+
mvn --version         # Should show Maven 3.8+
docker --version      # Should show Docker 20.10+
docker-compose --version # Should show Docker Compose 1.29+
```

### 5.2 Production Environment

```
OS: Ubuntu 22.04 LTS or Amazon Linux 2
Java Runtime: OpenJDK 17 (minimal)
RAM: 1GB minimum (2GB recommended)
Disk Space: 50GB (SSD recommended)
Network: Outbound HTTPS, SSH (22), HTTP (80), HTTPS (443)
Database: PostgreSQL 13+ (AWS RDS)
Storage: AWS S3
```

---

## 6. Quick Setup

### 6.1 Local Development Setup (5 minutes)

```bash
# 1. Clone repository
git clone https://github.com/your-org/direct-upload.git
cd direct-upload

# 2. Start services
docker-compose up -d

# 3. Wait for services to be healthy
docker-compose ps

# 4. Verify database connection
docker exec direct-upload-postgres psql -U uploaduser -d direct_upload_db -c "SELECT 1"

# 5. Create S3 bucket in LocalStack
docker exec direct-upload-localstack \
  awslocal s3 mb s3://direct-upload-bucket

# 6. Run application
mvn spring-boot:run

# 7. Access application
open http://localhost:8080
```

### 6.2 Environment Variable Verification

```bash
# Check that environment variables are loaded
curl http://localhost:8080/api/health

# Expected response:
# {"status":"UP"}
```

---

## 7. Secrets Management

### 7.1 Local Development

Use `.env` file (keep out of Git):

```bash
# Create .env
cp .env.example .env

# Edit .env with development values
echo "DB_PASSWORD=dev-password" >> .env
echo "JWT_SECRET=$(openssl rand -base64 32)" >> .env

# Add to .gitignore
echo ".env" >> .gitignore
```

### 7.2 AWS Secrets Manager (Production)

```bash
# Create secrets
aws secretsmanager create-secret \
  --name prod/db-password \
  --secret-string "your-secure-db-password"

aws secretsmanager create-secret \
  --name prod/jwt-secret \
  --secret-string "$(openssl rand -base64 32)"

# Reference in application
# Use ${aws:secretsmanager:secret-name} syntax in env
```

### 7.3 Environment Variable Rotation

```bash
# Rotate JWT secret
CURRENT_SECRET=$JWT_SECRET
NEW_SECRET=$(openssl rand -base64 32)

# Update AWS Secrets Manager
aws secretsmanager update-secret \
  --secret-id prod/jwt-secret \
  --secret-string "$NEW_SECRET"

# Restart application to pick up new secret
docker-compose restart app
```

---

## 8. Performance Tuning

### 8.1 Database Connection Pool

```properties
# HikariCP (default connection pool)
spring.datasource.hikari.maximum-pool-size=20  # Increase if many concurrent uploads
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=20000
```

### 8.2 JVM Tuning (Docker)

```dockerfile
ENTRYPOINT ["java", \
  "-Xmx512m",                    # Max heap: 512MB
  "-Xms256m",                    # Initial heap: 256MB
  "-XX:+UseG1GC",                # G1 garbage collector
  "-XX:MaxGCPauseMillis=200",    # Max pause time
  "-Djava.security.egd=file:/dev/./urandom",
  "-jar", "app.jar"]
```

### 8.3 Spring Boot Tuning

```properties
# Request handling
server.tomcat.threads.max=200
server.tomcat.accept-count=100
server.tomcat.max-connections=10000

# Compression
server.compression.enabled=true
server.compression.min-response-size=1024
```

---

## 9. Monitoring Configuration

### 9.1 Actuator Endpoints

```properties
# Enable actuator endpoints
management.endpoints.web.exposure.include=health,info,metrics,prometheus
management.endpoint.health.show-details=when-authorized
management.metrics.export.prometheus.enabled=true
```

### 9.2 Health Checks

```bash
# Basic health check
curl http://localhost:8080/actuator/health

# Detailed metrics
curl http://localhost:8080/actuator/metrics

# Prometheus format
curl http://localhost:8080/actuator/prometheus
```

---

**Last Updated**: December 14, 2025  
**Configuration Version**: 1.0

