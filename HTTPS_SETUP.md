# 🔒 HTTPS Setup Guide

## Overview

You have **two options** for enabling HTTPS:

| Option | Recommended For | Complexity | Performance |
|--------|----------------|------------|-------------|
| **Option 1: Reverse Proxy** | Production ⭐ | Easy | Best |
| **Option 2: Spring Boot SSL** | Small deployments | Medium | Good |

---

## Option 1: Reverse Proxy (RECOMMENDED) ⭐

### Why This is Better:
- ✅ Better performance (nginx handles SSL)
- ✅ Easy SSL certificate management (Let's Encrypt auto-renewal)
- ✅ Can load balance multiple app instances
- ✅ Spring Boot code unchanged
- ✅ Industry standard approach

### Setup Steps:

#### 1. Install nginx
```bash
# Ubuntu/Debian
sudo apt-get update
sudo apt-get install nginx

# macOS
brew install nginx
```

#### 2. Get SSL Certificate (Let's Encrypt - Free)
```bash
# Install certbot
sudo apt-get install certbot python3-certbot-nginx

# Get certificate for your domain
sudo certbot --nginx -d api.yourdomain.com

# Test auto-renewal
sudo certbot renew --dry-run
```

#### 3. Configure nginx

Create `/etc/nginx/sites-available/auth-service`:

```nginx
# HTTP redirect to HTTPS
server {
    listen 80;
    server_name api.yourdomain.com;
    return 301 https://$server_name$request_uri;
}

# HTTPS configuration
server {
    listen 443 ssl http2;
    server_name api.yourdomain.com;

    # SSL Certificate (certbot manages these)
    ssl_certificate /etc/letsencrypt/live/api.yourdomain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/api.yourdomain.com/privkey.pem;

    # SSL Security Settings
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers 'ECDHE-ECDSA-AES128-GCM-SHA256:ECDHE-RSA-AES128-GCM-SHA256:ECDHE-ECDSA-AES256-GCM-SHA384:ECDHE-RSA-AES256-GCM-SHA384';
    ssl_prefer_server_ciphers on;
    ssl_session_cache shared:SSL:10m;
    ssl_session_timeout 10m;

    # HSTS (HTTP Strict Transport Security)
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;

    # Additional Security Headers
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-XSS-Protection "1; mode=block" always;

    # Proxy to Spring Boot app
    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header X-Forwarded-Host $server_name;

        # WebSocket support (if needed)
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }

    # Rate limiting
    limit_req_zone $binary_remote_addr zone=login_limit:10m rate=5r/s;
    location /api/auth/login {
        limit_req zone=login_limit burst=10 nodelay;
        proxy_pass http://localhost:8080;
    }
}
```

#### 4. Enable and Test
```bash
# Enable site
sudo ln -s /etc/nginx/sites-available/auth-service /etc/nginx/sites-enabled/

# Test configuration
sudo nginx -t

# Reload nginx
sudo systemctl reload nginx

# Check status
sudo systemctl status nginx
```

#### 5. Update application-prod.properties

**COMMENT OUT** the Spring Boot SSL lines:
```properties
# Server Configuration
server.port=8080  # Keep internal port as 8080

# SSL Configuration - DISABLED (nginx handles SSL)
#server.ssl.enabled=true
#server.ssl.key-store=classpath:keystore.p12
#server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}
```

#### 6. Start Your App
```bash
./start-prod.sh
```

Your app will be accessible at: `https://api.yourdomain.com`

---

## Option 2: Spring Boot Built-in SSL

### When to Use:
- Small deployment without reverse proxy
- Development/testing environment
- Heroku, AWS Elastic Beanstalk, etc.

### Setup Steps:

#### 1. Generate SSL Certificate

**For Development (Self-Signed):**
```bash
keytool -genkeypair \
  -alias authservice \
  -keyalg RSA \
  -keysize 2048 \
  -storetype PKCS12 \
  -keystore src/main/resources/keystore.p12 \
  -validity 3650

# Enter keystore password when prompted
```

**For Production (Let's Encrypt):**
```bash
# Get certificate from Let's Encrypt
sudo certbot certonly --standalone -d api.yourdomain.com

# Convert to PKCS12
sudo openssl pkcs12 -export \
  -in /etc/letsencrypt/live/api.yourdomain.com/fullchain.pem \
  -inkey /etc/letsencrypt/live/api.yourdomain.com/privkey.pem \
  -out keystore.p12 \
  -name authservice

# Move to resources
sudo cp keystore.p12 src/main/resources/
```

#### 2. Configuration Already Added

The following is already configured in `application-prod.properties`:
```properties
# Server Configuration
server.port=8443
server.http.port=8080

# SSL Configuration
server.ssl.enabled=true
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}
server.ssl.key-store-type=PKCS12
server.ssl.key-alias=authservice

# SSL Protocols
server.ssl.enabled-protocols=TLSv1.2,TLSv1.3
security.require-ssl=true
```

And `HttpsRedirectConfig.java` is created to redirect HTTP → HTTPS.

#### 3. Set Environment Variable

Edit `start-prod.sh`:
```bash
export SSL_KEYSTORE_PASSWORD="your-keystore-password"
```

#### 4. Start Application
```bash
./start-prod.sh
```

Your app will be accessible at:
- `https://localhost:8443` (HTTPS)
- `http://localhost:8080` (redirects to HTTPS)

---

## Testing HTTPS

### 1. Test Locally
```bash
# Test HTTPS endpoint
curl -k https://localhost:8443/api/auth/health

# Test redirect (if using Option 2)
curl -v http://localhost:8080/api/auth/health
```

### 2. Test SSL Configuration
```bash
# Check certificate
openssl s_client -connect api.yourdomain.com:443 -servername api.yourdomain.com

# Test SSL strength
nmap --script ssl-enum-ciphers -p 443 api.yourdomain.com
```

### 3. Online SSL Tests
- **SSL Labs:** https://www.ssllabs.com/ssltest/
- **SecurityHeaders:** https://securityheaders.com/

---

## Troubleshooting

### Certificate Issues
```bash
# Check keystore
keytool -list -v -keystore src/main/resources/keystore.p12 -storetype PKCS12

# Verify certificate dates
openssl x509 -in cert.pem -noout -dates
```

### nginx Issues
```bash
# Check nginx error log
sudo tail -f /var/log/nginx/error.log

# Test config
sudo nginx -t

# Reload without downtime
sudo nginx -s reload
```

### Port Issues
```bash
# Check what's using port 443/8443
sudo lsof -i :443
sudo lsof -i :8443

# Kill process if needed
sudo kill -9 <PID>
```

---

## Production Deployment

### Environment Variables Checklist
```bash
# Required for production
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL="jdbc:postgresql://..."
export DATABASE_USERNAME="..."
export DATABASE_PASSWORD="..."
export JWT_SECRET="..." # openssl rand -base64 64
export EMAIL_USERNAME="..."
export EMAIL_PASSWORD="..."
export CORS_ALLOWED_ORIGINS="https://your-frontend.com"

# If using Spring Boot SSL (Option 2)
export SSL_KEYSTORE_PASSWORD="..."
```

### Docker Deployment

**Dockerfile with SSL:**
```dockerfile
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy SSL certificate (if using Option 2)
COPY keystore.p12 /app/keystore.p12

# Copy application
COPY build/libs/*.jar app.jar

# Expose ports
EXPOSE 8080 8443

# Run with production profile
ENTRYPOINT ["java", "-jar", "-Dspring.profiles.active=prod", "app.jar"]
```

### systemd Service

Create `/etc/systemd/system/auth-service.service`:
```ini
[Unit]
Description=Auth Service
After=network.target

[Service]
Type=simple
User=authservice
WorkingDirectory=/opt/auth-service
ExecStart=/opt/auth-service/start-prod.sh
Restart=on-failure
RestartSec=10

# Environment variables
Environment="SPRING_PROFILES_ACTIVE=prod"
Environment="JWT_SECRET=..."
Environment="DATABASE_URL=..."

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable auth-service
sudo systemctl start auth-service
```

---

## Summary

✅ **Option 1 (Recommended):** nginx reverse proxy
- Use this for production deployments
- Better performance and easier maintenance
- Free SSL with Let's Encrypt auto-renewal

✅ **Option 2:** Spring Boot SSL
- Use for simple deployments or cloud platforms
- Built-in HTTPS support
- Manual certificate management

Both options are configured and ready to use! Choose based on your deployment scenario.
