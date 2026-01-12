-- PostgreSQL Database Setup for Auth Service
-- Run this script to create the production database

-- Create database
CREATE DATABASE authdb;

-- Create user with secure password
-- IMPORTANT: Change 'your_secure_password_here' to a strong password!
CREATE USER auth_user WITH ENCRYPTED PASSWORD 'your_secure_password_here';

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE authdb TO auth_user;

-- Connect to the database
\c authdb

-- Grant schema permissions (required for PostgreSQL 15+)
GRANT ALL ON SCHEMA public TO auth_user;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO auth_user;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO auth_user;

-- Success message
\echo '✅ Database setup complete!'
\echo ''
\echo 'Database: authdb'
\echo 'User: auth_user'
\echo ''
\echo '⚠️  IMPORTANT: Remember to:'
\echo '   1. Change the password in this file before running'
\echo '   2. Update DATABASE_PASSWORD in start-prod.sh'
\echo '   3. Test connection: psql -U auth_user -d authdb -h localhost'
