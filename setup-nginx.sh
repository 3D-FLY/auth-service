#!/bin/bash

# nginx Setup Script for Option 1
# This script guides you through setting up nginx with SSL for your auth service

set -e

echo "🔒 nginx + SSL Setup for Auth Service"
echo "======================================"
echo ""

# Check if running on Linux/macOS
if [[ "$OSTYPE" == "darwin"* ]]; then
    SYSTEM="macOS"
    NGINX_SITES_DIR="/opt/homebrew/etc/nginx/servers"
elif [[ -f /etc/debian_version ]]; then
    SYSTEM="Ubuntu/Debian"
    NGINX_SITES_DIR="/etc/nginx/sites-available"
else
    echo "⚠️  Unsupported system. This script works on macOS and Ubuntu/Debian."
    exit 1
fi

echo "📍 Detected system: $SYSTEM"
echo ""

# Step 1: Install nginx
echo "Step 1: Installing nginx..."
echo "======================================"
if [[ "$SYSTEM" == "macOS" ]]; then
    if ! command -v nginx &> /dev/null; then
        echo "Installing nginx via Homebrew..."
        brew install nginx
    else
        echo "✅ nginx already installed"
    fi
elif [[ "$SYSTEM" == "Ubuntu/Debian" ]]; then
    if ! command -v nginx &> /dev/null; then
        echo "Installing nginx..."
        sudo apt-get update
        sudo apt-get install -y nginx
    else
        echo "✅ nginx already installed"
    fi
fi
echo ""

# Step 2: Get domain name
echo "Step 2: Domain Configuration"
echo "======================================"
echo "Enter your domain name (e.g., api.yourdomain.com):"
echo "For local testing, use: localhost"
read -p "Domain: " DOMAIN

if [ -z "$DOMAIN" ]; then
    echo "❌ Domain is required!"
    exit 1
fi

echo "✅ Using domain: $DOMAIN"
echo ""

# Step 3: SSL Certificate
echo "Step 3: SSL Certificate Setup"
echo "======================================"

if [ "$DOMAIN" == "localhost" ]; then
    echo "⚠️  Using localhost - skipping SSL certificate (development mode)"
    USE_SSL="false"
    PORT=80
else
    echo "Choose SSL certificate option:"
    echo "1. Let's Encrypt (Free, recommended for production)"
    echo "2. Self-signed certificate (For testing)"
    echo "3. I already have a certificate"
    read -p "Choice (1/2/3): " SSL_CHOICE

    case $SSL_CHOICE in
        1)
            echo ""
            echo "📝 Let's Encrypt Setup Instructions:"
            echo "======================================"
            if [[ "$SYSTEM" == "Ubuntu/Debian" ]]; then
                echo "Run these commands:"
                echo ""
                echo "  sudo apt-get install certbot python3-certbot-nginx"
                echo "  sudo certbot --nginx -d $DOMAIN"
                echo ""
                echo "After getting the certificate, run this script again."
            else
                echo "Run these commands:"
                echo ""
                echo "  brew install certbot"
                echo "  sudo certbot certonly --standalone -d $DOMAIN"
                echo ""
                echo "After getting the certificate, run this script again."
            fi
            echo ""
            read -p "Have you already obtained the certificate? (y/n): " HAS_CERT
            if [ "$HAS_CERT" != "y" ]; then
                echo "Please obtain the certificate first, then run this script again."
                exit 0
            fi
            CERT_PATH="/etc/letsencrypt/live/$DOMAIN/fullchain.pem"
            KEY_PATH="/etc/letsencrypt/live/$DOMAIN/privkey.pem"
            USE_SSL="true"
            PORT=443
            ;;
        2)
            echo "Generating self-signed certificate..."
            sudo mkdir -p /etc/nginx/ssl
            sudo openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
                -keyout /etc/nginx/ssl/$DOMAIN.key \
                -out /etc/nginx/ssl/$DOMAIN.crt \
                -subj "/C=US/ST=State/L=City/O=Organization/CN=$DOMAIN"
            CERT_PATH="/etc/nginx/ssl/$DOMAIN.crt"
            KEY_PATH="/etc/nginx/ssl/$DOMAIN.key"
            USE_SSL="true"
            PORT=443
            echo "✅ Self-signed certificate generated"
            ;;
        3)
            echo "Enter the path to your SSL certificate:"
            read -p "Certificate path: " CERT_PATH
            echo "Enter the path to your private key:"
            read -p "Key path: " KEY_PATH
            USE_SSL="true"
            PORT=443
            ;;
        *)
            echo "❌ Invalid choice"
            exit 1
            ;;
    esac
fi
echo ""

# Step 4: Create nginx configuration
echo "Step 4: Creating nginx configuration..."
echo "======================================"

if [ "$USE_SSL" == "true" ]; then
    # HTTPS configuration
    NGINX_CONFIG="# HTTP redirect to HTTPS
server {
    listen 80;
    server_name $DOMAIN;
    return 301 https://\$server_name\$request_uri;
}

# HTTPS configuration
server {
    listen 443 ssl http2;
    server_name $DOMAIN;

    # SSL Certificate
    ssl_certificate $CERT_PATH;
    ssl_certificate_key $KEY_PATH;

    # SSL Security Settings
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers 'ECDHE-ECDSA-AES128-GCM-SHA256:ECDHE-RSA-AES128-GCM-SHA256:ECDHE-ECDSA-AES256-GCM-SHA384:ECDHE-RSA-AES256-GCM-SHA384';
    ssl_prefer_server_ciphers on;
    ssl_session_cache shared:SSL:10m;
    ssl_session_timeout 10m;

    # Security Headers
    add_header Strict-Transport-Security \"max-age=31536000; includeSubDomains\" always;
    add_header X-Frame-Options \"SAMEORIGIN\" always;
    add_header X-Content-Type-Options \"nosniff\" always;
    add_header X-XSS-Protection \"1; mode=block\" always;

    # Proxy to Spring Boot app
    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_set_header X-Forwarded-Host \$server_name;

        # WebSocket support
        proxy_http_version 1.1;
        proxy_set_header Upgrade \$http_upgrade;
        proxy_set_header Connection \"upgrade\";
    }

    # Rate limiting for auth endpoints
    location /api/auth/login {
        limit_req zone=login_limit burst=10 nodelay;
        proxy_pass http://localhost:8080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}

# Rate limit zone definition
limit_req_zone \$binary_remote_addr zone=login_limit:10m rate=5r/s;
"
else
    # HTTP only (localhost development)
    NGINX_CONFIG="server {
    listen 80;
    server_name $DOMAIN;

    # Proxy to Spring Boot app
    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_set_header X-Forwarded-Host \$server_name;
    }
}
"
fi

# Write configuration
CONFIG_FILE="$NGINX_SITES_DIR/auth-service"

if [[ "$SYSTEM" == "macOS" ]]; then
    mkdir -p "$NGINX_SITES_DIR"
    echo "$NGINX_CONFIG" | sudo tee "$CONFIG_FILE" > /dev/null
else
    echo "$NGINX_CONFIG" | sudo tee "$CONFIG_FILE" > /dev/null
    # Enable site on Ubuntu/Debian
    sudo ln -sf "$CONFIG_FILE" /etc/nginx/sites-enabled/auth-service
fi

echo "✅ nginx configuration created at: $CONFIG_FILE"
echo ""

# Step 5: Test and reload nginx
echo "Step 5: Testing nginx configuration..."
echo "======================================"
sudo nginx -t

if [ $? -eq 0 ]; then
    echo "✅ nginx configuration is valid"
    echo ""
    echo "Reloading nginx..."
    if [[ "$SYSTEM" == "macOS" ]]; then
        sudo brew services restart nginx
    else
        sudo systemctl reload nginx
        sudo systemctl enable nginx
    fi
    echo "✅ nginx reloaded successfully"
else
    echo "❌ nginx configuration test failed!"
    exit 1
fi
echo ""

# Step 6: Summary
echo "🎉 Setup Complete!"
echo "======================================"
echo ""
echo "Your auth service is now configured to run behind nginx."
echo ""
echo "Next steps:"
echo ""
echo "1. Start your Spring Boot application:"
echo "   ./gradlew bootRun --args='--spring.profiles.active=prod'"
echo ""

if [ "$USE_SSL" == "true" ]; then
    echo "2. Access your service at: https://$DOMAIN"
    echo ""
    echo "3. Update your frontend CORS configuration:"
    echo "   export CORS_ALLOWED_ORIGINS=https://$DOMAIN"
else
    echo "2. Access your service at: http://$DOMAIN"
    echo ""
    echo "⚠️  Remember: You're running HTTP (no SSL) - only use for development!"
fi

echo ""
echo "📝 To check nginx status:"
if [[ "$SYSTEM" == "macOS" ]]; then
    echo "   brew services list"
else
    echo "   sudo systemctl status nginx"
fi

echo ""
echo "📝 To view nginx logs:"
if [[ "$SYSTEM" == "macOS" ]]; then
    echo "   tail -f /opt/homebrew/var/log/nginx/error.log"
else
    echo "   sudo tail -f /var/log/nginx/error.log"
fi

echo ""
echo "✅ All done!"
