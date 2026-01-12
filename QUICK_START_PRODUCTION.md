# ⚡ Quick Start: Go Live in 30 Minutes

This is the fastest path to production. Follow these steps in order.

## Prerequisites
- [ ] You have a domain name (e.g., api.yourdomain.com)
- [ ] Server with Ubuntu/Debian (or macOS for testing)
- [ ] Port 80 and 443 are available

---

## Step 1: Secure Debug Endpoint (2 minutes)

```bash
# Option A: Add @PreAuthorize annotation
# Open: src/main/java/com/auth/service/controller/AuthController.java
# Add: @PreAuthorize("hasRole('ADMIN')") above debugToken() method

# Option B: Remove the method entirely (more secure)
```

---

## Step 2: Add Rate Limiting (5 minutes)

```bash
# 1. Add dependency to build.gradle
echo "
    // Rate limiting
    implementation 'com.bucket4j:bucket4j-core:8.10.0'
    implementation 'com.github.vladimir-bukhtoyarov:bucket4j-jcache:8.10.0'
" >> build.gradle

# 2. Copy RateLimitFilter.java from PRODUCTION_CHECKLIST.md

# 3. Update SecurityConfig.java to add @EnableMethodSecurity and register filter

# 4. Rebuild
./gradlew clean build
```

---

## Step 3: Set Up PostgreSQL (5 minutes)

```bash
# Install PostgreSQL
sudo apt-get update
sudo apt-get install postgresql postgresql-contrib -y

# Create database
sudo -u postgres psql << EOF
CREATE DATABASE authdb;
CREATE USER auth_user WITH ENCRYPTED PASSWORD 'YOUR_SECURE_PASSWORD_HERE';
GRANT ALL PRIVILEGES ON DATABASE authdb TO auth_user;
\c authdb
GRANT ALL ON SCHEMA public TO auth_user;
\q
EOF

# Test connection
psql -U auth_user -d authdb -h localhost
```

---

## Step 4: Generate Secrets (1 minute)

```bash
# Generate JWT secret
openssl rand -base64 64

# Save this output - you'll need it in the next step
```

---

## Step 5: Configure Environment (3 minutes)

Edit `start-prod.sh`:

```bash
#!/bin/bash

# Database
export DATABASE_URL="jdbc:postgresql://localhost:5432/authdb"
export DATABASE_USERNAME="auth_user"
export DATABASE_PASSWORD="your_password_from_step_3"

# JWT Secret (paste output from Step 4)
export JWT_SECRET="paste_your_generated_secret_here"

# Email (you already have this)
export MAIL_USERNAME="your-email@gmail.com"
export MAIL_PASSWORD="rmmpypqzbsawesws"
export MAIL_FROM="noreply@yourdomain.com"

# CORS (CRITICAL - replace with your actual domain!)
export CORS_ALLOWED_ORIGINS="https://yourdomain.com"

# Server
export PORT=8080
export SPRING_PROFILES_ACTIVE=prod

# Start
echo "🚀 Starting auth-service in PRODUCTION mode..."
echo "📧 Email: $MAIL_USERNAME"
echo "🌐 CORS: $CORS_ALLOWED_ORIGINS"
echo "🗄️  Database: $DATABASE_URL"
./gradlew bootRun
```

```bash
chmod +x start-prod.sh
```

---

## Step 6: Set Up HTTPS with nginx (5 minutes)

```bash
# Run the automated setup script
./setup-nginx.sh

# When prompted:
# - Enter your domain: api.yourdomain.com
# - Choose SSL option 1 (Let's Encrypt) for production
# - Follow the prompts
```

---

## Step 7: First Run Test (3 minutes)

```bash
# Start the application
./start-prod.sh

# In another terminal, test endpoints:

# 1. Health check
curl http://localhost:8080/api/auth/health

# 2. Test registration
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Test",
    "lastName": "User",
    "email": "your-test-email@gmail.com",
    "password": "TestPass123",
    "confirmPassword": "TestPass123",
    "role": "SELLER",
    "authenticationType": "EMAIL_PASSWORD"
  }'

# 3. Check your email for verification code

# 4. Test rate limiting (6th request should fail with 429)
for i in {1..6}; do
  echo "Attempt $i:"
  curl -X POST http://localhost:8080/api/auth/login \
    -H "Content-Type: application/json" \
    -d '{"email":"test@test.com","password":"wrong"}'
  echo ""
done
```

---

## Step 8: Deploy (5 minutes)

```bash
# Create systemd service
sudo nano /etc/systemd/system/auth-service.service
```

Paste this:

```ini
[Unit]
Description=Auth Service
After=network.target postgresql.service

[Service]
Type=simple
User=$USER
WorkingDirectory=/path/to/auth-service
ExecStart=/path/to/auth-service/start-prod.sh
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
```

```bash
# Enable and start service
sudo systemctl daemon-reload
sudo systemctl enable auth-service
sudo systemctl start auth-service
sudo systemctl status auth-service

# Check logs
sudo journalctl -u auth-service -f
```

---

## Step 9: Final Verification (1 minute)

```bash
# Test from public internet
curl https://api.yourdomain.com/api/auth/health

# Test HTTPS is working
curl -I https://api.yourdomain.com

# Test rate limiting
# Try to login 6 times quickly - 6th should fail

# Register test user from frontend
# Verify email is sent and received
```

---

## ✅ GO/NO-GO Checklist

Before announcing to users:

- [ ] Health endpoint returns 200: `curl https://yourdomain.com/api/auth/health`
- [ ] Can register new user (test@test.com)
- [ ] Email arrives with verification code
- [ ] Can verify email with code
- [ ] Can login after verification
- [ ] JWT cookie is set (check browser DevTools)
- [ ] Can refresh token
- [ ] Can logout
- [ ] Rate limiting works (6th login attempt fails)
- [ ] HTTPS certificate is valid (no browser warnings)
- [ ] Frontend can connect (test from your app)
- [ ] CORS works (no CORS errors in console)

---

## 🔥 If Something Breaks

### Service won't start
```bash
sudo journalctl -u auth-service -n 50 --no-pager
# Check for errors
```

### Database connection failed
```bash
psql -U auth_user -d authdb -h localhost
# If this fails, check DATABASE_PASSWORD in start-prod.sh
```

### Email not sending
```bash
# Test SMTP with Python
python3 -c "
import smtplib
server = smtplib.SMTP('smtp.gmail.com', 587)
server.starttls()
server.login('your-email@gmail.com', 'rmmpypqzbsawesws')
print('✅ Email credentials work!')
server.quit()
"
```

### nginx not working
```bash
sudo nginx -t
sudo systemctl status nginx
sudo tail -f /var/log/nginx/error.log
```

### Rate limiting not working
```bash
# Check if RateLimitFilter is registered
curl -v http://localhost:8080/api/auth/login
# Look for X-RateLimit headers (if you added them)
```

---

## 🎯 You're Done!

Your auth service is now:
- ✅ Running on HTTPS
- ✅ Using production database (PostgreSQL)
- ✅ Rate limited against attacks
- ✅ Sending beautiful HTML emails
- ✅ Secured with strong JWT secrets
- ✅ Ready for real users

---

## 📊 Next: Monitor & Maintain

Set up monitoring (optional but recommended):

```bash
# Add to build.gradle
implementation 'org.springframework.boot:spring-boot-starter-actuator'

# Add to application-prod.properties
management.endpoints.web.exposure.include=health,info,metrics
management.endpoints.web.base-path=/actuator

# Monitor
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/metrics
```

Set up backups:

```bash
# Create backup script
cat > /opt/backup-authdb.sh << 'EOF'
#!/bin/bash
BACKUP_DIR="/opt/backups"
DATE=$(date +%Y%m%d_%H%M%S)
mkdir -p $BACKUP_DIR
pg_dump -U auth_user authdb > $BACKUP_DIR/authdb_$DATE.sql
find $BACKUP_DIR -name "authdb_*.sql" -mtime +7 -delete
EOF

chmod +x /opt/backup-authdb.sh

# Schedule daily backups
(crontab -l 2>/dev/null; echo "0 2 * * * /opt/backup-authdb.sh") | crontab -
```

---

**Total time: ~30 minutes** ⏱️

For detailed explanations, see `PRODUCTION_CHECKLIST.md`
