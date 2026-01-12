# 🚀 nginx Setup - Quick Start Guide

## Option 1: Automated Setup (Easiest)

Run the automated setup script:

```bash
./setup-nginx.sh
```

The script will:
1. ✅ Install nginx (if not installed)
2. ✅ Ask for your domain name
3. ✅ Help you set up SSL certificate
4. ✅ Create nginx configuration
5. ✅ Test and reload nginx

Follow the prompts and you're done! 🎉

---

## Option 2: Manual Setup

### For Development (localhost, no SSL)

**1. Install nginx:**
```bash
# macOS
brew install nginx

# Ubuntu/Debian
sudo apt-get update
sudo apt-get install nginx
```

**2. Create nginx config:**

**macOS:** `/opt/homebrew/etc/nginx/servers/auth-service`

**Ubuntu/Debian:** `/etc/nginx/sites-available/auth-service`

```nginx
server {
    listen 80;
    server_name localhost;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

**3. Enable and start nginx:**
```bash
# Ubuntu/Debian
sudo ln -s /etc/nginx/sites-available/auth-service /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl reload nginx

# macOS
sudo nginx -t
sudo brew services restart nginx
```

**4. Start your app:**
```bash
./gradlew bootRun
```

**5. Access at:** `http://localhost`

---

### For Production (with SSL)

**1. Get SSL certificate (Let's Encrypt - Free):**
```bash
# Install certbot
sudo apt-get install certbot python3-certbot-nginx

# Get certificate
sudo certbot --nginx -d api.yourdomain.com
```

**2. certbot will automatically:**
- ✅ Get the SSL certificate
- ✅ Configure nginx
- ✅ Set up auto-renewal

**3. Or manually create `/etc/nginx/sites-available/auth-service`:**
```nginx
# HTTP redirect to HTTPS
server {
    listen 80;
    server_name api.yourdomain.com;
    return 301 https://$server_name$request_uri;
}

# HTTPS
server {
    listen 443 ssl http2;
    server_name api.yourdomain.com;

    ssl_certificate /etc/letsencrypt/live/api.yourdomain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/api.yourdomain.com/privkey.pem;

    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

**4. Enable and reload:**
```bash
sudo ln -s /etc/nginx/sites-available/auth-service /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl reload nginx
```

**5. Start your app:**
```bash
./gradlew bootRun --args='--spring.profiles.active=prod'
```

**6. Access at:** `https://api.yourdomain.com`

---

## Testing

### Test nginx is running:
```bash
# Check status
sudo systemctl status nginx  # Linux
brew services list           # macOS

# Test configuration
sudo nginx -t
```

### Test your endpoints:
```bash
# Health check
curl http://localhost/api/auth/health

# Or with HTTPS
curl https://api.yourdomain.com/api/auth/health
```

### View logs:
```bash
# nginx logs
sudo tail -f /var/log/nginx/error.log

# Your app logs
./gradlew bootRun  # See console output
```

---

## Troubleshooting

### nginx won't start
```bash
# Check what's using port 80/443
sudo lsof -i :80
sudo lsof -i :443

# Check nginx error log
sudo tail -f /var/log/nginx/error.log
```

### Certificate issues
```bash
# Test certificate renewal
sudo certbot renew --dry-run

# Check certificate dates
sudo certbot certificates
```

### Can't access the service
```bash
# 1. Check nginx is running
sudo systemctl status nginx

# 2. Check your Spring Boot app is running
curl http://localhost:8080/api/auth/health

# 3. Check nginx config
sudo nginx -t
```

---

## Summary

**Easiest way:**
```bash
./setup-nginx.sh
```

**What you need:**
- ✅ Domain name (for production) or use localhost (for dev)
- ✅ SSL certificate (Let's Encrypt is free!)
- ✅ nginx installed
- ✅ Your Spring Boot app running on port 8080

**That's it!** Your auth service will be accessible via HTTPS with nginx handling all the SSL/TLS stuff. 🔒
