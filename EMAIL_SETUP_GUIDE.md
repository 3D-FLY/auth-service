# 📧 Real Email Configuration Guide

This guide shows you how to configure real SMTP email sending instead of console mock emails.

## 🔧 Quick Setup (Gmail Example)

### 1. **Update Application Properties**

Replace your `application.properties` email configuration:

```properties
# Email Configuration - REAL EMAIL SENDING
app.email.mock=false

# Gmail SMTP Configuration
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true
spring.mail.from=your-email@gmail.com

# Enable mail health check
management.health.mail.enabled=true
```

### 2. **Gmail App Password Setup**

1. **Enable 2FA** on your Gmail account
2. **Go to**: Google Account Settings → Security → App passwords
3. **Generate** a new app password for "Mail"
4. **Use** this generated password (not your regular Gmail password)

### 3. **Environment Variables** (Recommended)

For security, use environment variables:

```properties
spring.mail.username=${EMAIL_USERNAME:your-email@gmail.com}
spring.mail.password=${EMAIL_PASSWORD:your-app-password}
spring.mail.from=${EMAIL_FROM:your-email@gmail.com}
```

Then set environment variables:
```bash
export EMAIL_USERNAME=your-email@gmail.com
export EMAIL_PASSWORD=your-generated-app-password
export EMAIL_FROM=your-email@gmail.com
```

## 📧 Email Provider Configurations

### 🔵 **Gmail**
```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### 🔴 **Outlook/Hotmail**
```properties
spring.mail.host=smtp-mail.outlook.com
spring.mail.port=587
spring.mail.username=your-email@outlook.com
spring.mail.password=your-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### 🟡 **Yahoo**
```properties
spring.mail.host=smtp.mail.yahoo.com
spring.mail.port=587
spring.mail.username=your-email@yahoo.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### 🟠 **Custom SMTP**
```properties
spring.mail.host=mail.your-domain.com
spring.mail.port=587
spring.mail.username=noreply@your-domain.com
spring.mail.password=your-smtp-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

### 📬 **Amazon SES**
```properties
spring.mail.host=email-smtp.us-east-1.amazonaws.com
spring.mail.port=587
spring.mail.username=your-aws-access-key
spring.mail.password=your-aws-secret-key
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

## 🔐 Security Best Practices

### 1. **Use Environment Variables**
```bash
# Create .env file (don't commit to git)
EMAIL_USERNAME=your-email@gmail.com
EMAIL_PASSWORD=your-app-password
EMAIL_FROM=noreply@yourapp.com
```

### 2. **App Passwords (Gmail)**
- ✅ Enable 2-Factor Authentication
- ✅ Generate app-specific password
- ❌ Don't use your regular password

### 3. **Production Environment**
```properties
# Production configuration
spring.mail.username=${EMAIL_USERNAME}
spring.mail.password=${EMAIL_PASSWORD}
spring.mail.from=${EMAIL_FROM:noreply@yourapp.com}
```

## 🧪 Testing Your Configuration

### 1. **Check Application Logs**
```bash
# Should see successful connection
INFO  o.s.mail.javamail.JavaMailSenderImpl - JavaMail version: 1.6.2
```

### 2. **Test Registration**
1. Start your application
2. Go to `http://localhost:8080`
3. Register with your real email
4. Check your inbox for verification code!

### 3. **Health Check**
```bash
curl http://localhost:8080/actuator/health
```

Should show mail status as "UP":
```json
{
  "status": "UP",
  "components": {
    "mail": {
      "status": "UP",
      "details": {
        "location": "smtp.gmail.com:587"
      }
    }
  }
}
```

## 🎨 Email Templates

The service sends beautiful HTML emails:

### 📧 **Verification Email**
```
Subject: Email Verification - Authentication Service

Hi John,

Welcome to Authentication Service! 🎉

Your verification code is: 123456

This code will expire in 15 minutes.

Best regards,
Authentication Service Team
```

### 🎉 **Welcome Email** (after verification)
```
Subject: Welcome to Authentication Service!

Hi John,

Your email has been successfully verified! 🎊

You can now enjoy full access to our authentication service.

Welcome aboard!

Best regards,
Authentication Service Team
```

## ⚡ Quick Commands

### **Enable Real Email**
```bash
# Edit application.properties
sed -i 's/app.email.mock=true/app.email.mock=false/' src/main/resources/application.properties
```

### **Gmail Configuration** (replace with your details)
```bash
echo "
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.from=your-email@gmail.com
" >> src/main/resources/application.properties
```

## 🔍 Troubleshooting

### **Common Issues:**

#### **"Authentication failed"**
- ✅ Use app password, not regular password
- ✅ Enable 2FA on Gmail
- ✅ Check username/password

#### **"Could not connect to SMTP host"**
- ✅ Check internet connection
- ✅ Verify SMTP host and port
- ✅ Check firewall settings

#### **"Relay access denied"**
- ✅ Enable SMTP authentication
- ✅ Use correct credentials
- ✅ Check SMTP provider settings

### **Debug Mode:**
```properties
logging.level.org.springframework.mail=DEBUG
logging.level.javax.mail=DEBUG
```

## 🚀 Production Deployment

### **Docker Environment**
```dockerfile
ENV EMAIL_USERNAME=your-email@gmail.com
ENV EMAIL_PASSWORD=your-app-password
ENV EMAIL_FROM=noreply@yourapp.com
```

### **Kubernetes Secret**
```yaml
apiVersion: v1
kind: Secret
metadata:
  name: email-config
type: Opaque
data:
  username: <base64-encoded-email>
  password: <base64-encoded-app-password>
```

## ✅ Final Checklist

- [ ] Set `app.email.mock=false`
- [ ] Configure SMTP settings
- [ ] Set up app password (Gmail)
- [ ] Use environment variables
- [ ] Test with real email
- [ ] Check application logs
- [ ] Verify health endpoint

Once configured, you'll receive beautiful verification emails in your inbox instead of console logs! 📧✨
