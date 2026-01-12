# Liquibase Database Migration Setup

## ✅ What Was Done

Your database schema is now managed by **Liquibase** instead of Hibernate auto-DDL. This is a production-ready approach that gives you:

- ✅ Version-controlled database schema
- ✅ Reproducible migrations
- ✅ Rollback capability
- ✅ Audit trail of all changes
- ✅ Works with both H2 (dev) and PostgreSQL (prod)

---

## 📁 File Structure

```
src/main/resources/db/
└── changelog/
    ├── db.changelog-master.yaml          # Main changelog file
    └── changes/
        ├── 01-create-users-table.yaml
        └── 02-create-email-verifications-table.yaml
```

---

## 🔧 Configuration Changes

### build.gradle
```gradle
// Added Liquibase dependency
implementation 'org.liquibase:liquibase-core'
```

### application.properties (H2 - Development)
```properties
# Changed from: spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.hibernate.ddl-auto=none

# Added Liquibase
spring.liquibase.enabled=true
spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml
```

### application-prod.properties (PostgreSQL - Production)
```properties
# Changed from: spring.jpa.hibernate.ddl-auto=validate
spring.jpa.hibernate.ddl-auto=none

# Added Liquibase
spring.liquibase.enabled=true
spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml
```

---

## 🗄️ Current Database Schema

### Table: `users`

| Column                    | Type          | Constraints           |
|---------------------------|---------------|-----------------------|
| id                        | BIGINT        | PK, Auto Increment    |
| email                     | VARCHAR(255)  | NOT NULL, UNIQUE      |
| password                  | VARCHAR(255)  | NOT NULL              |
| first_name                | VARCHAR(100)  | NOT NULL              |
| last_name                 | VARCHAR(100)  | NOT NULL              |
| role                      | VARCHAR(20)   | NOT NULL              |
| enabled                   | BOOLEAN       | NOT NULL, Default: true |
| account_non_expired       | BOOLEAN       | NOT NULL, Default: true |
| account_non_locked        | BOOLEAN       | NOT NULL, Default: true |
| credentials_non_expired   | BOOLEAN       | NOT NULL, Default: true |
| email_verified            | BOOLEAN       | NOT NULL, Default: false |
| created_at                | TIMESTAMP     | NOT NULL, Default: CURRENT_TIMESTAMP |
| last_login_at             | TIMESTAMP     | NULL                  |
| email_verified_at         | TIMESTAMP     | NULL                  |

**Constraints:**
- CHECK: role IN ('ADMIN', 'SELLER', 'SUPPLIER')

### Table: `email_verifications`

| Column     | Type         | Constraints                         |
|------------|--------------|-------------------------------------|
| id         | BIGINT       | PK, Auto Increment                  |
| email      | VARCHAR(255) | NOT NULL, Indexed                   |
| code       | VARCHAR(6)   | NOT NULL, Indexed                   |
| created_at | TIMESTAMP    | NOT NULL, Default: CURRENT_TIMESTAMP |
| expires_at | TIMESTAMP    | NOT NULL                            |
| verified   | BOOLEAN      | NOT NULL, Default: false            |
| attempts   | INTEGER      | NOT NULL, Default: 0                |

**Indexes:**
- idx_email_verifications_email (email)
- idx_email_verifications_code (code)

---

## 🚀 How It Works

### When You Start the App

1. **Liquibase checks** the database for the `DATABASECHANGELOG` table
2. If it doesn't exist, Liquibase creates it
3. Liquibase runs all changesets that haven't been executed yet
4. Each changeset is recorded in `DATABASECHANGELOG` with:
   - ID
   - Author
   - Filename
   - Checksum
   - Execution time

### Liquibase Tables

Liquibase creates two tracking tables automatically:

- **DATABASECHANGELOG**: Records all executed changesets
- **DATABASECHANGELOGLOCK**: Prevents concurrent migrations

---

## 🧪 Testing

### Test Locally (H2)

```bash
# Start the application
./gradlew bootRun

# You should see Liquibase output in the logs:
# "Running Changeset: db/changelog/changes/01-create-users-table.yaml..."
# "Running Changeset: db/changelog/changes/02-create-email-verifications-table.yaml..."

# Access H2 Console
http://localhost:8080/h2-console

# Login with:
# JDBC URL: jdbc:h2:mem:authdb
# User: sa
# Password: (blank)

# Check tables exist:
SELECT * FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC';

# You should see:
# - USERS
# - EMAIL_VERIFICATIONS
# - DATABASECHANGELOG
# - DATABASECHANGELOGLOCK
```

### Test Production (PostgreSQL)

```bash
# Set up PostgreSQL first (see POSTGRESQL_SETUP.md)

# Start in production mode
./start-prod.sh

# You should see Liquibase output in the logs

# Connect to PostgreSQL
psql -U auth_user -d authdb -h localhost

# Check tables
\dt

# You should see:
#  public | users                  | table
#  public | email_verifications    | table
#  public | databasechangelog      | table
#  public | databasechangeloglock  | table

# Check changelog
SELECT * FROM databasechangelog;

# Exit
\q
```

---

## ➕ Adding New Migrations

When you need to change the schema (add columns, create tables, etc.):

### Step 1: Create a New Changeset File

```bash
# Create new file with incremented number
touch src/main/resources/db/changelog/changes/03-add-user-phone-number.yaml
```

### Step 2: Write the Changeset

```yaml
databaseChangeLog:
  - changeSet:
      id: 03-add-user-phone-number
      author: your-name
      changes:
        - addColumn:
            tableName: users
            columns:
              - column:
                  name: phone_number
                  type: VARCHAR(20)
                  constraints:
                    nullable: true
      rollback:
        - dropColumn:
            tableName: users
            columnName: phone_number
```

### Step 3: Add to Master Changelog

Edit `db.changelog-master.yaml`:

```yaml
databaseChangeLog:
  - include:
      file: db/changelog/changes/01-create-users-table.yaml
  - include:
      file: db/changelog/changes/02-create-email-verifications-table.yaml
  - include:
      file: db/changelog/changes/03-add-user-phone-number.yaml  # Add this
```

### Step 4: Run the Migration

```bash
# Just restart your app
./gradlew bootRun

# Liquibase will automatically detect and run the new changeset
```

---

## 🔄 Rollback

If you need to rollback a migration:

### Option 1: Using Liquibase CLI (if installed)

```bash
# Rollback last changeset
liquibase rollback-count 1

# Rollback to specific date
liquibase rollback-to-date 2024-01-01

# Rollback to specific tag
liquibase rollback my-tag
```

### Option 2: Manual Rollback

Each changeset has a `rollback` section. You can execute those manually:

```sql
-- For example, to rollback 03-add-user-phone-number:
ALTER TABLE users DROP COLUMN phone_number;

-- Then delete from changelog
DELETE FROM databasechangelog WHERE id = '03-add-user-phone-number';
```

---

## 📝 Best Practices

### ✅ DO

1. **Never modify executed changesets**
   - Always create a new changeset to fix issues
   - Modifying executed changesets breaks checksum validation

2. **Always include rollback**
   - Define how to undo the change
   - Makes it safe to rollback if needed

3. **Use descriptive IDs**
   - Format: `##-what-it-does`
   - Example: `03-add-user-phone-number`

4. **Test migrations locally first**
   - Run on H2 dev database before production
   - Verify rollback works

5. **Keep changesets small and atomic**
   - One logical change per file
   - Easier to understand and rollback

### ❌ DON'T

1. **Don't modify executed changesets**
   - Create a new changeset instead

2. **Don't put DDL and data changes together**
   - Separate schema changes from data migrations

3. **Don't use `runAlways: true` unless necessary**
   - Changesets should run once

4. **Don't skip rollback definitions**
   - Always define how to undo changes

---

## 🔍 Troubleshooting

### "Validation Failed" Error

```
Caused by: liquibase.exception.ValidationFailedException:
Validation Failed: 1 change sets check sum was different
```

**Cause:** You modified a changeset after it was executed

**Fix:**
```bash
# Option 1: Revert your changes
git checkout db/changelog/changes/01-create-users-table.yaml

# Option 2: Clear checksum (NOT recommended for production)
UPDATE databasechangelog SET md5sum = NULL WHERE id = '01-create-users-table';
```

### Tables Not Created

```bash
# Check if Liquibase is enabled
grep liquibase src/main/resources/application.properties

# Should show:
# spring.liquibase.enabled=true

# Check logs for Liquibase errors
./gradlew bootRun | grep -i liquibase
```

### Lock Not Released

```
Waiting for changelog lock...
```

**Cause:** Previous migration was interrupted

**Fix:**
```sql
-- Clear the lock
DELETE FROM databasechangeloglock;
```

---

## 📊 Monitoring Migrations

### View Executed Changesets

```sql
-- All executed changesets
SELECT id, author, filename, dateexecuted, orderexecuted
FROM databasechangelog
ORDER BY orderexecuted;

-- Latest changeset
SELECT * FROM databasechangelog
ORDER BY dateexecuted DESC
LIMIT 1;
```

### View Changelog in Console

```bash
# Add this to application.properties for verbose output
logging.level.liquibase=INFO
```

---

## 🎯 Summary

### What Changed

- ✅ Hibernate DDL auto-generation **DISABLED**
- ✅ Liquibase **ENABLED** for both dev and prod
- ✅ Two initial migrations created
- ✅ Schema now version-controlled

### What Stays the Same

- ✅ Your Java entities (User, EmailVerification) unchanged
- ✅ Application code unchanged
- ✅ Development workflow unchanged

### Production Benefits

- ✅ Safe, traceable schema changes
- ✅ Can rollback if needed
- ✅ Works across all environments (H2, PostgreSQL, MySQL)
- ✅ Team can see database history in git
- ✅ CI/CD friendly

---

**Your database migrations are now production-ready!** 🚀

Any schema changes going forward should be added as new Liquibase changesets.
