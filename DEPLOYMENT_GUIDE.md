# AWS Deployment Guide - Secure Direct-to-Cloud File Upload

**Status**: Step-by-step production deployment guide

---

## Prerequisites

Before starting deployment, ensure you have:

1. **AWS Account** with appropriate permissions
2. **AWS CLI** installed and configured
3. **Docker** installed locally
4. **Docker Hub account** (optional, for image registry)
5. **Git** installed
6. **SSH key pair** for EC2 access

---

## Phase 1: AWS Infrastructure Setup

### Step 1.1: Create S3 Bucket

```bash
# Set variables
BUCKET_NAME="direct-upload-bucket-$(date +%s)"
REGION="us-east-1"

# Create bucket
aws s3api create-bucket \
  --bucket $BUCKET_NAME \
  --region $REGION

# Block public access (Security)
aws s3api put-public-access-block \
  --bucket $BUCKET_NAME \
  --public-access-block-configuration \
  "BlockPublicAcls=true,IgnorePublicAcls=true,BlockPublicPolicy=true,RestrictPublicBuckets=true"

# Enable versioning (Data protection)
aws s3api put-bucket-versioning \
  --bucket $BUCKET_NAME \
  --versioning-configuration Status=Enabled

# Enable encryption (Security)
aws s3api put-bucket-encryption \
  --bucket $BUCKET_NAME \
  --server-side-encryption-configuration '{
    "Rules": [
      {
        "ApplyServerSideEncryptionByDefault": {
          "SSEAlgorithm": "AES256"
        }
      }
    ]
  }'

# Enable access logging (Compliance)
aws s3api put-bucket-logging \
  --bucket $BUCKET_NAME \
  --bucket-logging-status '{
    "LoggingEnabled": {
      "TargetBucket": "'$BUCKET_NAME'-logs",
      "TargetPrefix": "access-logs/"
    }
  }'

# Set lifecycle policy (Cost optimization)
aws s3api put-bucket-lifecycle-configuration \
  --bucket $BUCKET_NAME \
  --lifecycle-configuration '{
    "Rules": [
      {
        "Id": "DeleteFailedUploads",
        "Filter": {"Prefix": "uploads/"},
        "NoncurrentVersionExpiration": {"NoncurrentDays": 30},
        "Status": "Enabled"
      }
    ]
  }'

echo "S3 Bucket created: $BUCKET_NAME"
```

### Step 1.2: Create RDS PostgreSQL Database

```bash
# Set variables
DB_IDENTIFIER="direct-upload-db"
MASTER_USERNAME="uploadadmin"
MASTER_PASSWORD="GenerateSecurePassword$(openssl rand -base64 12)"
DB_NAME="direct_upload_db"

# Create RDS instance
aws rds create-db-instance \
  --db-instance-identifier $DB_IDENTIFIER \
  --engine postgres \
  --engine-version 15.3 \
  --db-instance-class db.t3.micro \
  --allocated-storage 20 \
  --storage-type gp3 \
  --master-username $MASTER_USERNAME \
  --master-user-password "$MASTER_PASSWORD" \
  --database-name $DB_NAME \
  --db-security-groups default \
  --multi-az false \
  --storage-encrypted true \
  --backup-retention-period 7 \
  --enable-cloudwatch-logs-exports postgresql \
  --publicly-accessible false

# Wait for DB creation (takes 5-10 minutes)
aws rds wait db-instance-available --db-instance-identifier $DB_IDENTIFIER

# Get endpoint
DB_ENDPOINT=$(aws rds describe-db-instances \
  --db-instance-identifier $DB_IDENTIFIER \
  --query 'DBInstances[0].Endpoint.Address' \
  --output text)

echo "RDS Password: $MASTER_PASSWORD"
echo "RDS Endpoint: $DB_ENDPOINT"
echo "Store these securely!"
```

### Step 1.3: Create IAM Role for EC2

```bash
# Create role for EC2 to access S3
aws iam create-role \
  --role-name DirectUploadEC2Role \
  --assume-role-policy-document '{
    "Version": "2012-10-17",
    "Statement": [
      {
        "Effect": "Allow",
        "Principal": {
          "Service": "ec2.amazonaws.com"
        },
        "Action": "sts:AssumeRole"
      }
    ]
  }'

# Create policy for S3 access
aws iam put-role-policy \
  --role-name DirectUploadEC2Role \
  --policy-name S3BucketAccess \
  --policy-document '{
    "Version": "2012-10-17",
    "Statement": [
      {
        "Effect": "Allow",
        "Action": [
          "s3:GetObject",
          "s3:PutObject",
          "s3:DeleteObject",
          "s3:ListBucket"
        ],
        "Resource": [
          "arn:aws:s3:::'$BUCKET_NAME'",
          "arn:aws:s3:::'$BUCKET_NAME'/*"
        ]
      }
    ]
  }'

# Create instance profile
aws iam create-instance-profile \
  --instance-profile-name DirectUploadEC2Profile

# Add role to instance profile
aws iam add-role-to-instance-profile \
  --instance-profile-name DirectUploadEC2Profile \
  --role-name DirectUploadEC2Role
```

### Step 1.4: Create VPC and Security Groups

```bash
# Create VPC
VPC_ID=$(aws ec2 create-vpc \
  --cidr-block 10.0.0.0/16 \
  --tag-specifications 'ResourceType=vpc,Tags=[{Key=Name,Value=DirectUploadVPC}]' \
  --query 'Vpc.VpcId' \
  --output text)

# Create subnet
SUBNET_ID=$(aws ec2 create-subnet \
  --vpc-id $VPC_ID \
  --cidr-block 10.0.1.0/24 \
  --query 'Subnet.SubnetId' \
  --output text)

# Create Internet Gateway
IGW_ID=$(aws ec2 create-internet-gateway \
  --query 'InternetGateway.InternetGatewayId' \
  --output text)

# Attach IGW to VPC
aws ec2 attach-internet-gateway \
  --internet-gateway-id $IGW_ID \
  --vpc-id $VPC_ID

# Create security group
SG_ID=$(aws ec2 create-security-group \
  --group-name DirectUploadSG \
  --description "Security group for Direct Upload application" \
  --vpc-id $VPC_ID \
  --query 'GroupId' \
  --output text)

# Allow SSH (22)
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 22 \
  --cidr 0.0.0.0/0

# Allow HTTP (80)
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 80 \
  --cidr 0.0.0.0/0

# Allow HTTPS (443)
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 443 \
  --cidr 0.0.0.0/0

# Allow Application (8080)
aws ec2 authorize-security-group-ingress \
  --group-id $SG_ID \
  --protocol tcp \
  --port 8080 \
  --cidr 0.0.0.0/0

echo "VPC ID: $VPC_ID"
echo "Subnet ID: $SUBNET_ID"
echo "Security Group ID: $SG_ID"
```

---

## Phase 2: EC2 Instance Setup

### Step 2.1: Launch EC2 Instance

```bash
# Get latest Ubuntu 22.04 AMI
AMI_ID=$(aws ec2 describe-images \
  --owners 099720109477 \
  --filters "Name=name,Values=ubuntu/images/hvm-ssd/ubuntu-jammy-22.04-amd64-server-*" \
  --query 'Images | sort_by(@, &CreationDate) | [-1].ImageId' \
  --output text)

# Launch instance
INSTANCE_ID=$(aws ec2 run-instances \
  --image-id $AMI_ID \
  --instance-type t3.small \
  --key-name your-key-pair-name \
  --security-group-ids $SG_ID \
  --subnet-id $SUBNET_ID \
  --iam-instance-profile Name=DirectUploadEC2Profile \
  --tag-specifications 'ResourceType=instance,Tags=[{Key=Name,Value=DirectUploadApp}]' \
  --user-data file://user-data.sh \
  --query 'Instances[0].InstanceId' \
  --output text)

echo "EC2 Instance ID: $INSTANCE_ID"
```

### Step 2.2: Create user-data.sh

Create `user-data.sh` file:

```bash
#!/bin/bash
set -e

# Update system
apt-get update
apt-get upgrade -y

# Install Docker
curl -fsSL https://get.docker.com -o get-docker.sh
sh get-docker.sh

# Install Docker Compose
curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
chmod +x /usr/local/bin/docker-compose

# Install AWS CLI
apt-get install -y awscli

# Create application directory
mkdir -p /app/direct-upload
cd /app/direct-upload

# Create environment file (values will be set manually)
cat > .env << 'EOF'
# AWS Configuration
AWS_ACCESS_KEY_ID=your-access-key
AWS_SECRET_ACCESS_KEY=your-secret-key
AWS_S3_BUCKET_NAME=your-bucket-name
AWS_REGION=us-east-1

# Database Configuration
DB_HOST=your-rds-endpoint.rds.amazonaws.com
DB_PORT=5432
DB_NAME=direct_upload_db
DB_USER=uploadadmin
DB_PASSWORD=your-db-password

# JWT Configuration
JWT_SECRET=generate-with-openssl-rand-base64-32
CORS_ALLOWED_ORIGINS=https://your-domain.com

# Security
CALLBACK_SECRET=generate-with-openssl-rand-base64-32
EOF

# Set proper permissions
chmod 600 .env
chown -R ubuntu:ubuntu /app

# Enable Docker daemon on startup
systemctl enable docker
systemctl start docker

# Add ubuntu user to docker group
usermod -aG docker ubuntu

echo "EC2 initialization complete!"
```

### Step 2.3: Allocate Elastic IP

```bash
# Allocate Elastic IP
ALLOCATION_ID=$(aws ec2 allocate-address \
  --domain vpc \
  --tag-specifications 'ResourceType=elastic-ip,Tags=[{Key=Name,Value=DirectUploadEIP}]' \
  --query 'AllocationId' \
  --output text)

# Associate with instance
aws ec2 associate-address \
  --instance-id $INSTANCE_ID \
  --allocation-id $ALLOCATION_ID

# Get the public IP
PUBLIC_IP=$(aws ec2 describe-addresses \
  --allocation-ids $ALLOCATION_ID \
  --query 'Addresses[0].PublicIp' \
  --output text)

echo "Elastic IP: $PUBLIC_IP"
```

---

## Phase 3: Build and Push Docker Image

### Step 3.1: Build Docker Image Locally

```bash
cd direct-upload

# Build image
docker build -t direct-upload:latest .

# Tag for Docker Hub
docker tag direct-upload:latest your-docker-username/direct-upload:latest
```

### Step 3.2: Push to Docker Registry

```bash
# Login to Docker Hub
docker login

# Push image
docker push your-docker-username/direct-upload:latest

# Or use AWS ECR
aws ecr create-repository --repository-name direct-upload --region us-east-1

# Get ECR login
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin your-account-id.dkr.ecr.us-east-1.amazonaws.com

# Tag and push to ECR
docker tag direct-upload:latest your-account-id.dkr.ecr.us-east-1.amazonaws.com/direct-upload:latest
docker push your-account-id.dkr.ecr.us-east-1.amazonaws.com/direct-upload:latest
```

---

## Phase 4: Deploy on EC2

### Step 4.1: SSH into EC2 Instance

```bash
ssh -i your-key-pair.pem ubuntu@$PUBLIC_IP
```

### Step 4.2: Create Docker Compose File

On EC2, create `/app/direct-upload/docker-compose.yml`:

```yaml
version: '3.8'

services:
  app:
    image: your-docker-username/direct-upload:latest
    container_name: direct-upload-app
    ports:
      - "8080:8080"
    environment:
      - AWS_ACCESS_KEY_ID=${AWS_ACCESS_KEY_ID}
      - AWS_SECRET_ACCESS_KEY=${AWS_SECRET_ACCESS_KEY}
      - AWS_S3_BUCKET_NAME=${AWS_S3_BUCKET_NAME}
      - AWS_REGION=${AWS_REGION}
      - DB_HOST=${DB_HOST}
      - DB_PORT=${DB_PORT}
      - DB_NAME=${DB_NAME}
      - DB_USER=${DB_USER}
      - DB_PASSWORD=${DB_PASSWORD}
      - JWT_SECRET=${JWT_SECRET}
      - CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS}
      - CALLBACK_SECRET=${CALLBACK_SECRET}
    restart: always
    networks:
      - app-network
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      timeout: 10s
      retries: 3
      start_period: 40s

  nginx:
    image: nginx:alpine
    container_name: direct-upload-nginx
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf:ro
      - /etc/letsencrypt:/etc/letsencrypt:ro
    depends_on:
      - app
    restart: always
    networks:
      - app-network

networks:
  app-network:
    driver: bridge
```

### Step 4.3: Create Nginx Configuration

Create `/app/direct-upload/nginx.conf`:

```nginx
events {
    worker_connections 1024;
}

http {
    upstream app {
        server app:8080;
    }

    # Redirect HTTP to HTTPS
    server {
        listen 80;
        server_name _;
        location /.well-known/acme-challenge/ {
            root /var/www/certbot;
        }
        location / {
            return 301 https://$host$request_uri;
        }
    }

    # HTTPS configuration
    server {
        listen 443 ssl http2;
        server_name your-domain.com;

        # SSL certificates (Let's Encrypt)
        ssl_certificate /etc/letsencrypt/live/your-domain.com/fullchain.pem;
        ssl_certificate_key /etc/letsencrypt/live/your-domain.com/privkey.pem;

        # Security headers
        add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
        add_header X-Frame-Options "SAMEORIGIN" always;
        add_header X-Content-Type-Options "nosniff" always;
        add_header X-XSS-Protection "1; mode=block" always;
        add_header Referrer-Policy "no-referrer-when-downgrade" always;

        # Logging
        access_log /var/log/nginx/access.log;
        error_log /var/log/nginx/error.log;

        # Proxy settings
        location / {
            proxy_pass http://app;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            proxy_redirect off;
            
            # Timeouts for file uploads
            proxy_connect_timeout 60s;
            proxy_send_timeout 300s;
            proxy_read_timeout 300s;
        }
    }
}
```

### Step 4.4: Set Up SSL Certificate with Let's Encrypt

```bash
# Install certbot
sudo apt-get install -y certbot python3-certbot-nginx

# Get certificate
sudo certbot certonly --standalone \
  -d your-domain.com \
  -d www.your-domain.com \
  --email your-email@example.com \
  --agree-tos \
  --non-interactive

# Set auto-renewal
sudo systemctl enable certbot.timer
sudo systemctl start certbot.timer
```

### Step 4.5: Deploy Application

```bash
cd /app/direct-upload

# Pull latest image
docker-compose pull

# Start containers
docker-compose up -d

# Verify deployment
docker-compose ps
docker-compose logs -f app

# Health check
curl http://localhost:8080/actuator/health
```

---

## Phase 5: Post-Deployment Configuration

### Step 5.1: Update RDS Security Group

```bash
# Get application security group ID
APP_SG_ID=$(aws ec2 describe-instances \
  --instance-ids $INSTANCE_ID \
  --query 'Reservations[0].Instances[0].SecurityGroups[0].GroupId' \
  --output text)

# Create security group for RDS
RDS_SG_ID=$(aws ec2 create-security-group \
  --group-name DirectUploadDBSG \
  --description "Security group for RDS database" \
  --vpc-id $VPC_ID \
  --query 'GroupId' \
  --output text)

# Allow EC2 to access RDS
aws ec2 authorize-security-group-ingress \
  --group-id $RDS_SG_ID \
  --protocol tcp \
  --port 5432 \
  --source-security-group-id $APP_SG_ID

# Modify RDS to use new security group
aws rds modify-db-instance \
  --db-instance-identifier $DB_IDENTIFIER \
  --vpc-security-group-ids $RDS_SG_ID \
  --apply-immediately
```

### Step 5.2: Initialize Database

```bash
# SSH into EC2
ssh -i your-key-pair.pem ubuntu@$PUBLIC_IP

# Connect to database
psql -h $DB_HOST -U uploadadmin -d direct_upload_db << 'EOF'
-- Run database initialization scripts
\i /app/direct-upload/init.sql
EOF
```

### Step 5.3: Configure CloudWatch Monitoring

```bash
# Create CloudWatch dashboard
aws cloudwatch put-dashboard \
  --dashboard-name DirectUploadDashboard \
  --dashboard-body file://cloudwatch-dashboard.json
```

### Step 5.4: Set Up Log Monitoring

```bash
# Enable CloudWatch Logs for RDS
aws rds modify-db-instance \
  --db-instance-identifier $DB_IDENTIFIER \
  --cloudwatch-logs-export-configuration LogTypesToEnable=postgresql \
  --apply-immediately

# Create log group for application
aws logs create-log-group --log-group-name /aws/ec2/direct-upload

# Create alarms
aws cloudwatch put-metric-alarm \
  --alarm-name DirectUploadHighCPU \
  --alarm-description "Alert when CPU exceeds 80%" \
  --metric-name CPUUtilization \
  --namespace AWS/EC2 \
  --statistic Average \
  --period 300 \
  --threshold 80 \
  --comparison-operator GreaterThanThreshold \
  --evaluation-periods 2
```

---

## Phase 6: Backup and Disaster Recovery

### Step 6.1: Configure RDS Backups

```bash
# Already enabled during creation, but can adjust:
aws rds modify-db-instance \
  --db-instance-identifier $DB_IDENTIFIER \
  --backup-retention-period 30 \
  --preferred-backup-window "03:00-04:00" \
  --apply-immediately
```

### Step 6.2: Create Database Snapshots

```bash
# Manual snapshot
aws rds create-db-snapshot \
  --db-instance-identifier $DB_IDENTIFIER \
  --db-snapshot-identifier direct-upload-snapshot-$(date +%Y%m%d)

# List snapshots
aws rds describe-db-snapshots \
  --db-instance-identifier $DB_IDENTIFIER
```

### Step 6.3: Enable S3 Versioning & Lifecycle

```bash
# Already enabled, but verify:
aws s3api get-bucket-versioning --bucket $BUCKET_NAME
```

---

## Phase 7: Monitoring and Maintenance

### Step 7.1: Application Health Checks

```bash
# Check application status
curl https://your-domain.com/actuator/health

# View application logs
docker-compose logs -f app --tail 100
```

### Step 7.2: Database Maintenance

```bash
# Connect to database
psql -h $DB_ENDPOINT -U uploadadmin -d direct_upload_db

# Vacuum (cleanup)
VACUUM ANALYZE;

# Check table sizes
SELECT schemaname, tablename, pg_size_pretty(pg_total_relation_size(schemaname||'.'||tablename)) AS size
FROM pg_tables
WHERE schemaname NOT IN ('pg_catalog', 'information_schema')
ORDER BY pg_total_relation_size(schemaname||'.'||tablename) DESC;
```

### Step 7.3: Regular Backups

Create cron job for daily S3 backup:

```bash
# On EC2, create /app/direct-upload/backup.sh
#!/bin/bash
BACKUP_FILE="direct-upload-backup-$(date +%Y%m%d-%H%M%S).sql"
pg_dump -h $DB_HOST -U uploadadmin -d direct_upload_db -F c -b -v -f "$BACKUP_FILE"
aws s3 cp "$BACKUP_FILE" "s3://$BUCKET_NAME/backups/" --sse AES256

# Schedule with crontab
0 2 * * * /app/direct-upload/backup.sh
```

---

## Troubleshooting

### Container won't start
```bash
docker-compose logs app
docker-compose down
docker-compose up -d
```

### Database connection issues
```bash
# Test connectivity
psql -h $DB_HOST -U uploadadmin -d direct_upload_db -c "SELECT 1"

# Check security group rules
aws ec2 describe-security-groups --group-ids $RDS_SG_ID
```

### SSL Certificate issues
```bash
# Renew certificate manually
sudo certbot renew --dry-run

# Check certificate expiry
openssl x509 -in /etc/letsencrypt/live/your-domain.com/fullchain.pem -noout -dates
```

### High resource usage
```bash
# SSH into EC2
free -h  # Check memory
df -h    # Check disk space
top      # Check processes

# Scale up instance if needed
aws ec2 modify-instance-attribute --instance-id $INSTANCE_ID --instance-type t3.medium
```

---

## Cost Optimization

### Recommended Settings
- **EC2**: t3.small (1GB RAM) - $0.02/hour
- **RDS**: db.t3.micro (1GB RAM) - Free tier eligible
- **S3**: $0.023/GB stored
- **Data Transfer**: First 1GB/month free

### Cost Reduction Tips
1. Use EC2 Reserved Instances for 30-50% savings
2. Enable S3 Intelligent-Tiering for automatic cost optimization
3. Set S3 lifecycle policies to delete old uploads
4. Use CloudFront CDN only if needed
5. Monitor with AWS Cost Explorer

---

## Production Checklist

- [ ] SSL certificate installed and auto-renewal configured
- [ ] Database backups automated and tested
- [ ] CloudWatch alarms configured
- [ ] Security groups properly restricted
- [ ] IAM roles follow least privilege principle
- [ ] Application logs centralized
- [ ] Monitoring dashboard set up
- [ ] Disaster recovery plan documented
- [ ] Load testing completed
- [ ] Security audit passed
- [ ] DNS records updated to point to Elastic IP

---

**Last Updated**: December 14, 2025  
**AWS Region**: us-east-1  
**Estimated Monthly Cost**: $20-40 USD

