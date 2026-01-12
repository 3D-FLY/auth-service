# 🚀 Production Deployment Checklist

## 🔴 CRITICAL (Must Fix Before Going Live)

### 1. ✅ HTTPS Enabled
- [x] nginx configured with SSL
- [x] Security headers configured
- [x] Cookie secure flag enabled in prod

### 2. ❌ Change JWT Secret
**STATUS:** 🔴 CRITICAL - MUST CHANGE

**Current:** Using default dev secret
**Required:** Generate strong random secret

```bash
# Generate secret
openssl rand -base64 64

# Set environment variable
export JWT_SECRET="your-generated-secret-here"
```

### 3. ❌ Switch to Production Database
**STATUS:** 🔴 CRITICAL - Currently using H2 in-memory

**Current:** H2 in-memory (data lost on restart!)
**Required:** PostgreSQL or MySQL

**Action Required:**
- Set up PostgreSQL database
- Configure environment variables
- Run database migrations

### 4. ❌ Disable H2 Console
**STATUS:** 🔴 CRITICAL SECURITY RISK

**Current:** H2 console accessible at `/h2-console`
**Action:** Already disabled in `application-prod.properties` ✅

### 5. ❌ Secure/Remove Debug Endpoints
**STATUS:** 🔴 CRITICAL - Debug endpoint exposed

**Current:** `/api/auth/debug/token` is public
**Action:** Restrict to ADMIN only or remove

### 6. ⚠️ Configure CORS for Production
**STATUS:** 🟡 HIGH PRIORITY

**Current:** Not set for production domain
**Required:** Set your frontend domain

```bash
export CORS_ALLOWED_ORIGINS="https://your-frontend-domain.com"
```

### 7. ⚠️ Set Real Email Credentials
**STATUS:** 🟡 HIGH PRIORITY if using email

**Current:** Placeholder credentials
**Required:** Real Gmail app password

```bash
export EMAIL_USERNAME="your-email@gmail.com"
export EMAIL_PASSWORD="your-app-password"
```

---

## 🟡 HIGH PRIORITY (Important for Production)

### 8. Rate Limiting
**STATUS:** ❌ NOT IMPLEMENTED

**Risk:** Brute force attacks, DoS
**Action:** Add rate limiting (see below)

### 9. Database Connection Pooling
**STATUS:** ❌ NOT CONFIGURED

**Action:** Configure HikariCP settings

### 10. Monitoring & Alerting
**STATUS:** ❌ NOT SET UP

**Action:** Add Spring Boot Actuator + monitoring

### 11. Logging Strategy
**STATUS:** ⚠️ BASIC - Needs improvement

**Action:** Configure log aggregation (ELK, Datadog, etc.)

### 12. Backup Strategy
**STATUS:** ❌ NO BACKUPS

**Action:** Set up automated database backups

---

## 🟢 NICE TO HAVE (Recommended)

### 13. CI/CD Pipeline
### 14. Load Testing
### 15. Penetration Testing
### 16. API Documentation (Swagger/OpenAPI)
### 17. Health Check Monitoring
### 18. Error Tracking (Sentry)

---

## 📋 Environment Variables Checklist

```bash
# ✅ Complete this list before deployment

# Database (CRITICAL)
export DATABASE_URL="jdbc:postgresql://localhost:5432/authdb"
export DATABASE_USERNAME="auth_user"
export DATABASE_PASSWORD="secure-password-here"

# Security (CRITICAL)
export JWT_SECRET="$(openssl rand -base64 64)"

# Email (If using email verification)
export EMAIL_USERNAME="your-email@gmail.com"
export EMAIL_PASSWORD="your-app-password"

# CORS (CRITICAL for frontend)
export CORS_ALLOWED_ORIGINS="https://your-frontend-domain.com"

# Profile
export SPRING_PROFILES_ACTIVE=prod
```

---

## 🔧 Quick Fixes To Apply Now

---

## DETAILED FIXES

### Fix 1: Secure Debug Endpoint ⚠️ CRITICAL

**Problem:** `/api/auth/debug/token` is currently public and exposes token internals.

**Solution:** Restrict to ADMIN role only OR remove completely.

**Option A: Restrict to ADMIN (Recommended)**

Edit `src/main/java/com/auth/service/controller/AuthController.java`:

```java
@GetMapping("/debug/token")
@PreAuthorize("hasRole('ADMIN')") // Add this line
public ResponseEntity<Map<String, Object>> debugToken(HttpServletRequest request) {
    // ... existing code ...
}
```

Make sure you have this import:
```java
import org.springframework.security.access.prepost.PreAuthorize;
```

**Option B: Remove Endpoint (More Secure)**

Delete the entire `debugToken()` method from `AuthController.java`.

---

### Fix 2: Add Rate Limiting 🛡️

**Problem:** No protection against brute force attacks or API abuse.

**Solution:** Add rate limiting using Bucket4j library.

**Step 1: Add Dependency**

Edit `build.gradle`:

```gradle
dependencies {
    // ... existing dependencies ...

    // Rate limiting
    implementation 'com.bucket4j:bucket4j-core:8.10.0'
    implementation 'com.github.vladimir-bukhtoyarov:bucket4j-jcache:8.10.0'
}
```

**Step 2: Create Rate Limit Filter**

Create `src/main/java/com/auth/service/filter/RateLimitFilter.java`:

```java
package com.auth.service.filter;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String requestURI = request.getRequestURI();

        // Apply stricter rate limiting to auth endpoints
        if (requestURI.startsWith("/api/auth/login") ||
            requestURI.startsWith("/api/auth/register") ||
            requestURI.startsWith("/api/auth/verify-email")) {

            String key = getClientKey(request);
            Bucket bucket = resolveBucket(key, requestURI);

            if (bucket.tryConsume(1)) {
                filterChain.doFilter(request, response);
            } else {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write(
                    "{\"error\":\"Too many requests. Please try again later.\"}"
                );
            }
        } else {
            filterChain.doFilter(request, response);
        }
    }

    private Bucket resolveBucket(String key, String endpoint) {
        return cache.computeIfAbsent(key, k -> createBucket(endpoint));
    }

    private Bucket createBucket(String endpoint) {
        Bandwidth limit;

        if (endpoint.contains("/login") || endpoint.contains("/verify-email")) {
            // Login/verify: 5 requests per minute
            limit = Bandwidth.classic(5, Refill.intervally(5, Duration.ofMinutes(1)));
        } else if (endpoint.contains("/register")) {
            // Register: 3 requests per hour
            limit = Bandwidth.classic(3, Refill.intervally(3, Duration.ofHours(1)));
        } else {
            // Default: 20 requests per minute
            limit = Bandwidth.classic(20, Refill.intervally(20, Duration.ofMinutes(1)));
        }

        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    private String getClientKey(HttpServletRequest request) {
        // Use IP address + User-Agent as key
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        String userAgent = request.getHeader("User-Agent");
        return ip + ":" + (userAgent != null ? userAgent.hashCode() : "unknown");
    }
}
```

**Step 3: Register Filter**

Edit `src/main/java/com/auth/service/config/SecurityConfig.java`:

```java
import com.auth.service.filter.RateLimitFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Add this for @PreAuthorize support
public class SecurityConfig {

    private final RateLimitFilter rateLimitFilter;

    public SecurityConfig(RateLimitFilter rateLimitFilter) {
        this.rateLimitFilter = rateLimitFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // ... existing config ...
            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

---

### Fix 3: Switch to Production Database 🗄️

**Problem:** Currently using H2 in-memory database (data lost on restart).

**Solution:** Set up PostgreSQL for production.

**Step 1: Install PostgreSQL**

```bash
# Ubuntu/Debian
sudo apt-get update
sudo apt-get install postgresql postgresql-contrib

# macOS
brew install postgresql@16
brew services start postgresql@16

# Verify installation
psql --version
```

**Step 2: Create Database and User**

```bash
# Connect to PostgreSQL
sudo -u postgres psql

# Run these SQL commands:
CREATE DATABASE authdb;
CREATE USER auth_user WITH ENCRYPTED PASSWORD 'your_secure_password_here';
GRANT ALL PRIVILEGES ON DATABASE authdb TO auth_user;

# PostgreSQL 15+ requires additional grants:
\c authdb
GRANT ALL ON SCHEMA public TO auth_user;

# Exit
\q
```

**Step 3: Add PostgreSQL Driver**

Edit `build.gradle` (if not already present):

```gradle
dependencies {
    // ... existing dependencies ...

    // PostgreSQL
    runtimeOnly 'org.postgresql:postgresql'
}
```

**Step 4: Run Migration**

```bash
# Rebuild with PostgreSQL dependency
./gradlew clean build

# Create schema migration (optional - Flyway)
# Or let Hibernate create tables on first run with:
# spring.jpa.hibernate.ddl-auto=create (FIRST TIME ONLY)
```

**Step 5: Update Environment Variables**

See environment variables section below.

---

### Fix 4: Generate Production Secrets 🔑

**Problem:** Using default development JWT secret.

**Solution:** Generate and set strong secrets.

**Generate JWT Secret:**

```bash
# Generate 64-byte random secret (512 bits)
openssl rand -base64 64

# Output example (use this entire string):
# xK9mP2vL7wQ8nR5tY3uI0oP4jH6gF1dS9aZ8xC7vB5nM4lK3jH2gF0dS9aZ8xC7vB==
```

**Set Environment Variable:**

```bash
# Temporarily (current session):
export JWT_SECRET="xK9mP2vL7wQ8nR5tY3uI0oP4jH6gF1dS9aZ8xC7vB5nM4lK3jH2gF0dS9aZ8xC7vB=="

# Permanently (add to start-prod.sh):
# Already in start-prod.sh template
```

**⚠️ IMPORTANT:** Never commit secrets to git!

Add to `.gitignore`:
```
# Secrets
start-prod.sh
.env
*.key
*.p12
keystore.p12
```

---

### Fix 5: Configure CORS for Production 🌐

**Problem:** CORS not set for production frontend domain.

**Solution:** Set your actual frontend URL.

```bash
export CORS_ALLOWED_ORIGINS="https://yourdomain.com,https://www.yourdomain.com"
```

Multiple origins (comma-separated):
```bash
export CORS_ALLOWED_ORIGINS="https://app.yourdomain.com,https://admin.yourdomain.com"
```

---

### Fix 6: Set Real Email Credentials 📧

**Problem:** Using placeholder/dev email credentials.

**Solution:** Set production Gmail app password.

**You already have:** `rmmpypqzbsawesws`

```bash
export MAIL_USERNAME="your-email@gmail.com"
export MAIL_PASSWORD="rmmpypqzbsawesws"
export MAIL_FROM="noreply@yourdomain.com"
```

---

### Fix 7: Update start-prod.sh

Edit `start-prod.sh` and fill in ALL environment variables:

```bash
#!/bin/bash

# 🔴 CRITICAL: Set these before running!

# Database Configuration
export DATABASE_URL="jdbc:postgresql://localhost:5432/authdb"
export DATABASE_USERNAME="auth_user"
export DATABASE_PASSWORD="YOUR_DB_PASSWORD_HERE"

# JWT Secret (CRITICAL - Generate new one!)
export JWT_SECRET="$(openssl rand -base64 64)"  # Or set manually

# Email Configuration
export MAIL_USERNAME="your-email@gmail.com"
export MAIL_PASSWORD="rmmpypqzbsawesws"
export MAIL_FROM="noreply@yourdomain.com"

# CORS Configuration (CRITICAL - Set your domain!)
export CORS_ALLOWED_ORIGINS="https://yourdomain.com"

# Server Configuration
export PORT=8080

# Profile
export SPRING_PROFILES_ACTIVE=prod

# Run application
echo "🚀 Starting auth-service in PRODUCTION mode..."
echo "📧 Email: $MAIL_USERNAME"
echo "🌐 CORS: $CORS_ALLOWED_ORIGINS"
echo "🗄️  Database: $DATABASE_URL"
echo ""

./gradlew bootRun
```

Make executable:
```bash
chmod +x start-prod.sh
```

---

## ✅ Pre-Launch Verification Checklist

Run these checks before going live:

### 1. Database Check
```bash
# Verify PostgreSQL is running
sudo systemctl status postgresql  # Linux
brew services list                # macOS

# Test connection
psql -U auth_user -d authdb -h localhost
```

### 2. Environment Variables Check
```bash
# Run this to verify all are set
echo "JWT_SECRET: ${JWT_SECRET:0:10}... (${#JWT_SECRET} chars)"
echo "DATABASE_URL: $DATABASE_URL"
echo "CORS_ALLOWED_ORIGINS: $CORS_ALLOWED_ORIGINS"
echo "MAIL_USERNAME: $MAIL_USERNAME"
```

### 3. Security Check
```bash
# Test debug endpoint is secured
curl http://localhost:8080/api/auth/debug/token
# Should return 401 or 403

# Test H2 console is disabled
curl http://localhost:8080/h2-console
# Should return 404
```

### 4. HTTPS Check
```bash
# Test SSL certificate
curl -I https://yourdomain.com/api/auth/health

# Check certificate expiration
openssl s_client -connect yourdomain.com:443 -servername yourdomain.com 2>/dev/null | openssl x509 -noout -dates
```

### 5. Rate Limiting Check
```bash
# Test rate limiting (should fail after 5 attempts)
for i in {1..6}; do
  echo "Attempt $i:"
  curl -X POST http://localhost:8080/api/auth/login \
    -H "Content-Type: application/json" \
    -d '{"email":"test@test.com","password":"wrong"}'
  echo ""
done
# 6th request should return 429 Too Many Requests
```

### 6. Email Test
```bash
# Register a test user and verify email is sent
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
```

---

## 🚀 Production Deployment Steps

### Step-by-Step Launch Process:

1. **Prepare Server**
   ```bash
   # Update system
   sudo apt-get update && sudo apt-get upgrade -y

   # Install Java 21
   sudo apt-get install openjdk-21-jdk
   java -version
   ```

2. **Set Up Database**
   ```bash
   # Install PostgreSQL
   sudo apt-get install postgresql postgresql-contrib

   # Create database (see Fix 3)
   sudo -u postgres psql -f setup-database.sql
   ```

3. **Clone and Build**
   ```bash
   cd /opt
   git clone <your-repo-url> auth-service
   cd auth-service
   chmod +x gradlew
   ./gradlew clean build -x test
   ```

4. **Configure Environment**
   ```bash
   # Copy and edit start-prod.sh
   nano start-prod.sh
   # Fill in ALL environment variables
   chmod +x start-prod.sh
   ```

5. **Set Up nginx** (if using Option 1)
   ```bash
   ./setup-nginx.sh
   # Follow prompts
   ```

6. **Test Locally First**
   ```bash
   ./start-prod.sh
   # Test all endpoints
   # Check logs for errors
   ```

7. **Create systemd Service**
   ```bash
   sudo nano /etc/systemd/system/auth-service.service
   # Paste service configuration (see HTTPS_SETUP.md)

   sudo systemctl daemon-reload
   sudo systemctl enable auth-service
   sudo systemctl start auth-service
   sudo systemctl status auth-service
   ```

8. **Monitor Logs**
   ```bash
   # Application logs
   sudo journalctl -u auth-service -f

   # nginx logs (if using)
   sudo tail -f /var/log/nginx/error.log
   sudo tail -f /var/log/nginx/access.log
   ```

9. **Final Tests**
   - Test registration flow
   - Test email delivery
   - Test login flow
   - Test JWT refresh
   - Test logout
   - Verify HTTPS certificate
   - Check rate limiting
   - Test CORS from frontend

---

## 📊 Post-Launch Monitoring

### Set Up Monitoring (RECOMMENDED)

**Add Spring Boot Actuator:**

Edit `build.gradle`:
```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-actuator'
}
```

Edit `application-prod.properties`:
```properties
# Actuator Configuration
management.endpoints.web.exposure.include=health,info,metrics
management.endpoints.web.base-path=/actuator
management.endpoint.health.show-details=when-authorized
```

**Monitor Key Metrics:**
```bash
# Health check
curl http://localhost:8080/actuator/health

# Metrics
curl http://localhost:8080/actuator/metrics
curl http://localhost:8080/actuator/metrics/http.server.requests
```

### Set Up Backups

**Database Backups:**
```bash
# Create backup script
cat > /opt/backup-authdb.sh << 'EOF'
#!/bin/bash
BACKUP_DIR="/opt/backups"
DATE=$(date +%Y%m%d_%H%M%S)
mkdir -p $BACKUP_DIR
pg_dump -U auth_user authdb > $BACKUP_DIR/authdb_$DATE.sql
# Keep only last 7 days
find $BACKUP_DIR -name "authdb_*.sql" -mtime +7 -delete
EOF

chmod +x /opt/backup-authdb.sh

# Add to crontab (daily at 2 AM)
crontab -e
# Add: 0 2 * * * /opt/backup-authdb.sh
```

---

## 🔥 Emergency Procedures

### If Something Goes Wrong:

**Rollback:**
```bash
sudo systemctl stop auth-service
# Fix issue
sudo systemctl start auth-service
```

**Check Logs:**
```bash
sudo journalctl -u auth-service -n 100 --no-pager
```

**Database Restore:**
```bash
psql -U auth_user authdb < /opt/backups/authdb_YYYYMMDD_HHMMSS.sql
```

**Certificate Renewal:**
```bash
sudo certbot renew
sudo systemctl reload nginx
```

---

## 📝 Summary: GO/NO-GO Checklist

Before launching, verify ALL of these are ✅:

- [ ] PostgreSQL database set up and tested
- [ ] Strong JWT secret generated and set
- [ ] All environment variables configured in start-prod.sh
- [ ] CORS set to production frontend domain
- [ ] Email credentials set and tested
- [ ] HTTPS enabled via nginx (or Spring Boot SSL)
- [ ] H2 console disabled (confirmed in prod config)
- [ ] Debug endpoint secured or removed
- [ ] Rate limiting implemented and tested
- [ ] Application builds successfully: `./gradlew clean build`
- [ ] Application starts successfully: `./start-prod.sh`
- [ ] Health endpoint returns 200: `curl http://localhost:8080/api/auth/health`
- [ ] Registration works and sends email
- [ ] Login works and returns JWT in cookie
- [ ] JWT contains role and authorities
- [ ] Logout works and blacklists token
- [ ] nginx configured and running (if using)
- [ ] SSL certificate valid and not expired
- [ ] Backups configured
- [ ] Monitoring set up (Actuator)
- [ ] All tests pass: `./gradlew test`
- [ ] Load tested with expected traffic
- [ ] Frontend can connect and authenticate

---

## 🎯 What You Have Now vs What's Needed

### ✅ You Already Have:
- Working authentication service with JWT
- Email verification with beautiful HTML emails
- Role-based access (ADMIN, SELLER, SUPPLIER)
- Cookie-based security (httpOnly, secure, sameSite)
- CSRF protection
- Device fingerprinting
- Token blacklisting
- nginx setup script
- HTTPS configuration ready
- Security headers configured
- Production properties file

### 🔴 Must Do Before Launch:
1. Generate and set production JWT secret
2. Set up PostgreSQL database
3. Secure/remove debug endpoint
4. Add rate limiting
5. Configure production CORS domain
6. Test everything end-to-end

### 🟡 Should Do Soon After Launch:
1. Set up monitoring (Actuator + external service)
2. Configure automated backups
3. Set up log aggregation
4. Configure database connection pooling
5. Load test the service

### 🟢 Nice to Have:
1. CI/CD pipeline
2. Penetration testing
3. API documentation (Swagger)
4. Error tracking (Sentry)
5. Performance monitoring (New Relic, Datadog)

---

**You're close! Focus on the 🔴 CRITICAL items first, then launch. 🚀**
