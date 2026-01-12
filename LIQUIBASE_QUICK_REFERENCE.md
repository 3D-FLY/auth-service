# Liquibase Quick Reference

## 🚀 Quick Start

```bash
# Just run your app - Liquibase runs automatically!
./gradlew bootRun

# Check the database tables were created
# H2: http://localhost:8080/h2-console
# PostgreSQL: psql -U auth_user -d authdb -h localhost
```

---

## 📁 File Structure

```
src/main/resources/db/
└── changelog/
    ├── db.changelog-master.yaml       ← Main file (includes all changes)
    └── changes/
        ├── 01-create-users-table.yaml
        └── 02-create-email-verifications-table.yaml
```

---

## ➕ Adding a New Migration

### 1. Create New File

```bash
nano src/main/resources/db/changelog/changes/03-your-change.yaml
```

### 2. Write the Changeset

**Add Column:**
```yaml
databaseChangeLog:
  - changeSet:
      id: 03-add-user-profile-picture
      author: your-name
      changes:
        - addColumn:
            tableName: users
            columns:
              - column:
                  name: profile_picture_url
                  type: VARCHAR(500)
      rollback:
        - dropColumn:
            tableName: users
            columnName: profile_picture_url
```

**Create Table:**
```yaml
databaseChangeLog:
  - changeSet:
      id: 04-create-sessions-table
      author: your-name
      changes:
        - createTable:
            tableName: sessions
            columns:
              - column:
                  name: id
                  type: BIGINT
                  autoIncrement: true
                  constraints:
                    primaryKey: true
              - column:
                  name: user_id
                  type: BIGINT
                  constraints:
                    nullable: false
              - column:
                  name: token
                  type: VARCHAR(500)
              - column:
                  name: created_at
                  type: TIMESTAMP
                  defaultValueComputed: CURRENT_TIMESTAMP
      rollback:
        - dropTable:
            tableName: sessions
```

**Add Index:**
```yaml
databaseChangeLog:
  - changeSet:
      id: 05-add-email-index
      author: your-name
      changes:
        - createIndex:
            tableName: users
            indexName: idx_users_email
            columns:
              - column:
                  name: email
      rollback:
        - dropIndex:
            tableName: users
            indexName: idx_users_email
```

**Rename Column:**
```yaml
databaseChangeLog:
  - changeSet:
      id: 06-rename-column
      author: your-name
      changes:
        - renameColumn:
            tableName: users
            oldColumnName: first_name
            newColumnName: given_name
            columnDataType: VARCHAR(100)
      rollback:
        - renameColumn:
            tableName: users
            oldColumnName: given_name
            newColumnName: first_name
            columnDataType: VARCHAR(100)
```

**Insert Data:**
```yaml
databaseChangeLog:
  - changeSet:
      id: 07-insert-admin-user
      author: your-name
      changes:
        - insert:
            tableName: users
            columns:
              - column:
                  name: email
                  value: admin@yourdomain.com
              - column:
                  name: password
                  value: $2a$12$encrypted_password_here
              - column:
                  name: first_name
                  value: Admin
              - column:
                  name: last_name
                  value: User
              - column:
                  name: role
                  value: ADMIN
              - column:
                  name: enabled
                  valueBoolean: true
              - column:
                  name: email_verified
                  valueBoolean: true
      rollback:
        - delete:
            tableName: users
            where: email = 'admin@yourdomain.com'
```

### 3. Add to Master Changelog

```bash
nano src/main/resources/db/changelog/db.changelog-master.yaml
```

```yaml
databaseChangeLog:
  - include:
      file: db/changelog/changes/01-create-users-table.yaml
  - include:
      file: db/changelog/changes/02-create-email-verifications-table.yaml
  - include:
      file: db/changelog/changes/03-your-change.yaml  # Add here
```

### 4. Run Migration

```bash
# Just restart your app
./gradlew bootRun

# Liquibase automatically runs new changesets
```

---

## 🔍 Checking Migration Status

### View in Database

```sql
-- H2 Console: http://localhost:8080/h2-console
-- PostgreSQL: psql -U auth_user -d authdb -h localhost

-- Show all executed migrations
SELECT id, author, filename, dateexecuted
FROM databasechangelog
ORDER BY orderexecuted;

-- Show last migration
SELECT * FROM databasechangelog
ORDER BY dateexecuted DESC
LIMIT 1;
```

### View in Logs

```bash
# See Liquibase output
./gradlew bootRun | grep -i liquibase
```

---

## 🔄 Common Operations

### Add NOT NULL to Existing Column

```yaml
databaseChangeLog:
  - changeSet:
      id: 08-make-column-not-null
      author: your-name
      changes:
        - addNotNullConstraint:
            tableName: users
            columnName: phone_number
            columnDataType: VARCHAR(20)
      rollback:
        - dropNotNullConstraint:
            tableName: users
            columnName: phone_number
```

### Add Foreign Key

```yaml
databaseChangeLog:
  - changeSet:
      id: 09-add-foreign-key
      author: your-name
      changes:
        - addForeignKeyConstraint:
            baseTableName: sessions
            baseColumnNames: user_id
            constraintName: fk_sessions_user_id
            referencedTableName: users
            referencedColumnNames: id
            onDelete: CASCADE
      rollback:
        - dropForeignKeyConstraint:
            baseTableName: sessions
            constraintName: fk_sessions_user_id
```

### Add Unique Constraint

```yaml
databaseChangeLog:
  - changeSet:
      id: 10-add-unique-constraint
      author: your-name
      changes:
        - addUniqueConstraint:
            tableName: users
            columnNames: phone_number
            constraintName: uk_users_phone_number
      rollback:
        - dropUniqueConstraint:
            tableName: users
            constraintName: uk_users_phone_number
```

### Modify Column Type

```yaml
databaseChangeLog:
  - changeSet:
      id: 11-modify-column-type
      author: your-name
      changes:
        - modifyDataType:
            tableName: users
            columnName: email
            newDataType: VARCHAR(320)  # Increased from 255
      rollback:
        - modifyDataType:
            tableName: users
            columnName: email
            newDataType: VARCHAR(255)
```

---

## ⚠️ Important Rules

### ✅ DO

- **Create new changesets** for every schema change
- **Test locally** before running in production
- **Include rollback** for every change
- **Use descriptive IDs** (e.g., `03-add-user-phone`)
- **Commit to git** after creating changesets

### ❌ DON'T

- **Modify executed changesets** (creates checksum errors)
- **Delete old changesets** (breaks history)
- **Skip rollback definitions** (makes it hard to undo)
- **Mix DDL and data** in same changeset (separate concerns)

---

## 🐛 Troubleshooting

### Checksum Validation Failed

```
Error: Validation Failed: changeset check sum was different
```

**Fix:**
```sql
-- Option 1: Revert your changes to the changeset file
git checkout db/changelog/changes/XX-file.yaml

-- Option 2: Clear checksum (development only!)
UPDATE databasechangelog SET md5sum = NULL WHERE id = 'changeset-id';
```

### Lock Not Released

```
Waiting for changelog lock...
```

**Fix:**
```sql
DELETE FROM databasechangeloglock;
```

### Migration Failed Midway

```bash
# Check what succeeded
SELECT * FROM databasechangelog ORDER BY dateexecuted DESC;

# Fix the issue in your changeset
# Clear the failed entry if needed
DELETE FROM databasechangelog WHERE id = 'failed-changeset-id';

# Restart app to retry
./gradlew bootRun
```

---

## 📊 Useful SQL Queries

```sql
-- Count total migrations
SELECT COUNT(*) as total_migrations FROM databasechangelog;

-- Migrations by author
SELECT author, COUNT(*) as count
FROM databasechangelog
GROUP BY author;

-- Recent migrations (last 5)
SELECT id, author, filename, dateexecuted
FROM databasechangelog
ORDER BY dateexecuted DESC
LIMIT 5;

-- Check if specific migration ran
SELECT * FROM databasechangelog WHERE id = 'your-changeset-id';
```

---

## 🎯 Cheat Sheet

| Task | Command/Action |
|------|----------------|
| Create migration | `nano src/main/resources/db/changelog/changes/XX-name.yaml` |
| Add to master | Edit `db.changelog-master.yaml` |
| Run migrations | `./gradlew bootRun` (automatic) |
| View status | `SELECT * FROM databasechangelog;` |
| Clear lock | `DELETE FROM databasechangeloglock;` |
| View tables | `\dt` (PostgreSQL) or H2 Console |

---

## 📚 More Examples

For complete examples and best practices, see: **LIQUIBASE_SETUP.md**

For detailed schema information, see: **PRODUCTION_CHECKLIST.md**
