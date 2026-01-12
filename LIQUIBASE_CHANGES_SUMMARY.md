# Liquibase Setup - Changes Summary

## ✅ What Was Done

Your database is now managed by **Liquibase** - a production-ready database migration tool.

---

## 📦 Changes Made

### 1. Added Liquibase Dependency

**File:** `build.gradle`

```gradle
// Added:
implementation 'org.liquibase:liquibase-core'
```

### 2. Created Liquibase Changelogs

**New Files:**

```
src/main/resources/db/
└── changelog/
    ├── db.changelog-master.yaml          # Main changelog
    └── changes/
        ├── 01-create-users-table.yaml     # Users table schema
        └── 02-create-email-verifications-table.yaml  # Email verifications
```

### 3. Updated Configuration

**File:** `application.properties` (H2 - Development)

```properties
# Changed:
spring.jpa.hibernate.ddl-auto=none  # Was: create-drop

# Added:
spring.liquibase.enabled=true
spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml
```

**File:** `application-prod.properties` (PostgreSQL - Production)

```properties
# Changed:
spring.jpa.hibernate.ddl-auto=none  # Was: validate

# Added:
spring.liquibase.enabled=true
spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml
```

---

## 🗄️ Database Schema Created

### Table: `users`
- id (BIGINT, PK, Auto Increment)
- email (VARCHAR, UNIQUE, NOT NULL)
- password (VARCHAR, NOT NULL)
- first_name (VARCHAR, NOT NULL)
- last_name (VARCHAR, NOT NULL)
- role (VARCHAR, NOT NULL) - CHECK constraint: ADMIN, SELLER, SUPPLIER
- enabled (BOOLEAN, Default: true)
- account_non_expired (BOOLEAN, Default: true)
- account_non_locked (BOOLEAN, Default: true)
- credentials_non_expired (BOOLEAN, Default: true)
- email_verified (BOOLEAN, Default: false)
- created_at (TIMESTAMP, Default: CURRENT_TIMESTAMP)
- last_login_at (TIMESTAMP, nullable)
- email_verified_at (TIMESTAMP, nullable)

### Table: `email_verifications`
- id (BIGINT, PK, Auto Increment)
- email (VARCHAR, NOT NULL, Indexed)
- code (VARCHAR(6), NOT NULL, Indexed)
- created_at (TIMESTAMP, Default: CURRENT_TIMESTAMP)
- expires_at (TIMESTAMP, NOT NULL)
- verified (BOOLEAN, Default: false)
- attempts (INTEGER, Default: 0)

### Liquibase Tracking Tables (Created Automatically)
- `databasechangelog` - Records all executed migrations
- `databasechangeloglock` - Prevents concurrent migrations

---

## 🚀 How to Use

### Testing Locally (No Changes!)

```bash
# Just run your app like before
./gradlew bootRun

# Liquibase will:
# 1. Create the DATABASECHANGELOG table
# 2. Run all migrations (01, 02)
# 3. Create your tables (users, email_verifications)

# Check tables in H2 Console
# http://localhost:8080/h2-console
# URL: jdbc:h2:mem:authdb
# User: sa
# Password: (blank)
```

### Production (PostgreSQL)

```bash
# Set up PostgreSQL first (see POSTGRESQL_SETUP.md)

# Run in production mode
./start-prod.sh

# Liquibase will create all tables in PostgreSQL

# Verify
psql -U auth_user -d authdb -h localhost -c "\dt"
```

---

## ➕ Adding New Migrations

When you need to change the schema (add column, create table, etc.):

```bash
# 1. Create new file
nano src/main/resources/db/changelog/changes/03-add-phone-to-users.yaml

# 2. Write changeset (see LIQUIBASE_QUICK_REFERENCE.md for examples)

# 3. Add to master
nano src/main/resources/db/changelog/db.changelog-master.yaml

# 4. Restart app - migration runs automatically
./gradlew bootRun
```

---

## 📚 Documentation Files

1. **LIQUIBASE_SETUP.md** - Complete guide
   - How Liquibase works
   - Testing instructions
   - Adding migrations
   - Rollback procedures
   - Best practices
   - Troubleshooting

2. **LIQUIBASE_QUICK_REFERENCE.md** - Quick reference
   - Common operations
   - Code examples
   - SQL queries
   - Cheat sheet

3. **LIQUIBASE_CHANGES_SUMMARY.md** - This file
   - What changed
   - Quick overview

---

## 🎯 Benefits

### Before (Hibernate DDL)
❌ No migration history
❌ Can't rollback changes
❌ Team members might have different schemas
❌ Not suitable for production
❌ No audit trail

### After (Liquibase)
✅ Version-controlled migrations
✅ Can rollback if needed
✅ Everyone has same schema
✅ Production-ready
✅ Full audit trail in database
✅ Works across all databases (H2, PostgreSQL, MySQL)

---

## ⚠️ Important Notes

### What Changed
- **Schema management:** Now handled by Liquibase
- **Configuration:** `ddl-auto` changed from `create-drop`/`validate` to `none`

### What Didn't Change
- **Your Java code:** No changes to entities or services
- **How you run the app:** Still `./gradlew bootRun`
- **Development workflow:** Works exactly the same

### Rules Going Forward
1. **Never modify executed changesets** - always create new ones
2. **Always include rollback** in your changesets
3. **Test locally first** before running in production
4. **Commit changeset files** to git

---

## 🧪 Verification

### Test 1: Check Files Exist

```bash
ls -la src/main/resources/db/changelog/

# You should see:
# db.changelog-master.yaml
# changes/01-create-users-table.yaml
# changes/02-create-email-verifications-table.yaml
```

### Test 2: Build Success

```bash
./gradlew clean build

# Should build without errors
```

### Test 3: Run and Check Tables

```bash
# Start app
./gradlew bootRun

# In another terminal, check H2 console
# http://localhost:8080/h2-console

# Or check logs for:
# "Running Changeset: db/changelog/changes/01-create-users-table.yaml"
# "Running Changeset: db/changelog/changes/02-create-email-verifications-table.yaml"
```

### Test 4: Verify Tracking Table

```sql
-- In H2 Console or PostgreSQL

-- Check migrations ran
SELECT * FROM databasechangelog;

-- Should show 2 rows:
-- 01-create-users-table
-- 02-create-email-verifications-table
```

---

## 🔄 What Happens on Next Startup

```
1. App starts
2. Liquibase checks DATABASECHANGELOG
3. Sees changesets 01 and 02 already executed
4. Skips them (already done)
5. App continues normal startup
```

Only **new** changesets will be executed!

---

## 📖 Next Steps

1. ✅ **Test locally** - Run `./gradlew bootRun` and verify tables are created

2. 📚 **Read the docs** - See LIQUIBASE_QUICK_REFERENCE.md for examples

3. ➕ **Try adding a migration** - Follow the guide to add a test column

4. 🚀 **Use in production** - When you deploy to prod, Liquibase will create the schema

---

## 🆘 Need Help?

### Common Issues

**Tables not created?**
- Check logs for Liquibase errors
- Verify `spring.liquibase.enabled=true`

**Checksum validation failed?**
- You modified an executed changeset
- See LIQUIBASE_SETUP.md troubleshooting section

**Lock not released?**
- Run: `DELETE FROM databasechangeloglock;`

### Documentation

- **Complete guide:** LIQUIBASE_SETUP.md
- **Quick reference:** LIQUIBASE_QUICK_REFERENCE.md
- **Examples:** See changeset files in `db/changelog/changes/`

---

**Your database is now production-ready with Liquibase!** 🚀

All future schema changes should be added as Liquibase changesets.
