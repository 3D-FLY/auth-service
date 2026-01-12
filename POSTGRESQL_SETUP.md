# PostgreSQL Setup for Production

This guide helps you set up PostgreSQL for production while keeping H2 for local development.

## Current Setup

✅ **Local Development:** Uses H2 (in-memory database)
- File: `application.properties`
- No setup needed, works out of the box

✅ **Production:** Uses PostgreSQL
- File: `application-prod.properties`
- Requires PostgreSQL installation

---

## Install PostgreSQL

### macOS
```bash
brew install postgresql@16
brew services start postgresql@16

# Verify installation
psql --version
```

### Ubuntu/Debian
```bash
sudo apt-get update
sudo apt-get install postgresql postgresql-contrib

# Start service
sudo systemctl start postgresql
sudo systemctl enable postgresql

# Verify installation
psql --version
```

---

## Create Database

### Option 1: Using SQL Script (Recommended)

1. **Edit the password in `setup-database.sql`:**
   ```bash
   nano setup-database.sql
   # Change 'your_secure_password_here' to a strong password
   ```

2. **Run the script:**
   ```bash
   # macOS
   psql postgres < setup-database.sql

   # Ubuntu/Debian
   sudo -u postgres psql < setup-database.sql
   ```

### Option 2: Manual Setup

```bash
# Connect to PostgreSQL
# macOS:
psql postgres

# Ubuntu/Debian:
sudo -u postgres psql

# Then run these commands:
CREATE DATABASE authdb;
CREATE USER auth_user WITH ENCRYPTED PASSWORD 'your_secure_password_here';
GRANT ALL PRIVILEGES ON DATABASE authdb TO auth_user;

-- Connect to authdb
\c authdb

-- Grant schema permissions (PostgreSQL 15+)
GRANT ALL ON SCHEMA public TO auth_user;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO auth_user;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO auth_user;

-- Exit
\q
```

---

## Test Database Connection

```bash
# Test connection
psql -U auth_user -d authdb -h localhost
# Enter the password you set

# If successful, you'll see:
# authdb=>

# Exit with:
\q
```

---

## Update Environment Variables

Edit `start-prod.sh` and set:

```bash
export DATABASE_URL="jdbc:postgresql://localhost:5432/authdb"
export DATABASE_USERNAME="auth_user"
export DATABASE_PASSWORD="the_password_you_set_above"
```

---

## First Run (Create Tables)

The first time you run in production mode, Hibernate will create all tables automatically.

**Option 1: Using start-prod.sh**
```bash
./start-prod.sh
```

**Option 2: Manual**
```bash
export SPRING_PROFILES_ACTIVE=prod
export DATABASE_URL="jdbc:postgresql://localhost:5432/authdb"
export DATABASE_USERNAME="auth_user"
export DATABASE_PASSWORD="your_password"

./gradlew bootRun
```

Watch the logs - you should see:
```
Hibernate: create table users (...)
Hibernate: create table verification_codes (...)
```

---

## Verify Tables Were Created

```bash
psql -U auth_user -d authdb -h localhost

# List all tables
\dt

# You should see:
#  public | users              | table | auth_user
#  public | verification_codes | table | auth_user

# Exit
\q
```

---

## Switch Between Local and Production

### Run Locally (H2 in-memory)
```bash
./gradlew bootRun
# Uses application.properties
# Data is lost when app stops
```

### Run Production (PostgreSQL)
```bash
./start-prod.sh
# Uses application-prod.properties
# Data persists in PostgreSQL
```

---

## Configuration Summary

### application.properties (Local Development)
```properties
# H2 Database
spring.datasource.url=jdbc:h2:mem:authdb
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect

# H2 Console enabled for development
spring.h2.console.enabled=true
```

### application-prod.properties (Production)
```properties
# PostgreSQL Database
spring.datasource.url=${DATABASE_URL:jdbc:postgresql://localhost:5432/authdb}
spring.datasource.username=${DATABASE_USERNAME:auth_user}
spring.datasource.password=${DATABASE_PASSWORD:secure_password}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect

# H2 Console disabled for security
spring.h2.console.enabled=false
```

---

## Troubleshooting

### Can't connect to PostgreSQL
```bash
# Check if PostgreSQL is running
# macOS:
brew services list

# Ubuntu:
sudo systemctl status postgresql

# Check PostgreSQL logs
# macOS:
tail -f /opt/homebrew/var/log/postgresql@16.log

# Ubuntu:
sudo tail -f /var/log/postgresql/postgresql-*.log
```

### Password authentication failed
```bash
# Reset password
psql postgres

ALTER USER auth_user WITH PASSWORD 'new_password';
\q

# Update start-prod.sh with new password
```

### Tables not created
```bash
# Check application logs for errors
# Make sure spring.jpa.hibernate.ddl-auto is set to:
# - 'update' or 'create' for first time
# - 'validate' after tables exist

# In application-prod.properties:
spring.jpa.hibernate.ddl-auto=update
```

---

## Security Best Practices

1. **Strong Password:** Use a strong password for auth_user
   ```bash
   # Generate strong password:
   openssl rand -base64 32
   ```

2. **Firewall:** Restrict PostgreSQL access
   ```bash
   # Only allow localhost connections
   # Edit /etc/postgresql/*/main/pg_hba.conf
   # Keep: local   all   all   peer
   ```

3. **Backups:** Set up automated backups (see PRODUCTION_CHECKLIST.md)

4. **Environment Variables:** Never commit passwords to git
   ```bash
   # Add to .gitignore:
   start-prod.sh
   .env
   ```

---

## Quick Reference

```bash
# Install PostgreSQL
brew install postgresql@16  # macOS
sudo apt-get install postgresql  # Ubuntu

# Create database
psql postgres < setup-database.sql

# Test connection
psql -U auth_user -d authdb -h localhost

# Run in production mode
./start-prod.sh

# Check tables
psql -U auth_user -d authdb -h localhost -c "\dt"

# View data
psql -U auth_user -d authdb -h localhost -c "SELECT * FROM users;"
```

---

**That's it! Your production database is ready.** 🚀

For local development, just use `./gradlew bootRun` - it will use H2 automatically.
