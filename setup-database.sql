-- ============================================================
-- setup-database.sql
-- Run this ONCE as a PostgreSQL superuser before starting the
-- Sheba Ledger Core Server for the first time.
--
--   psql -U postgres -f setup-database.sql
-- ============================================================

-- Create the application user if it doesn't already exist
-- Run this script with a secure password variable:
--   psql -U postgres -v DB_PASSWORD="$POSTGRES_PASSWORD" -f setup-database.sql
DO $$ BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'sheba') THEN
        EXECUTE format('CREATE USER sheba WITH PASSWORD %L', :'DB_PASSWORD');
        RAISE NOTICE 'User ''sheba'' created.';
    ELSE
        RAISE NOTICE 'User ''sheba'' already exists — skipping.';
    END IF;
END $$;

-- Create the Auth database for identity server
SELECT 'CREATE DATABASE sheba_auth OWNER sheba'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sheba_auth') \gexec

-- Create the Core Server database
SELECT 'CREATE DATABASE sheba_core OWNER sheba'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'sheba_core') \gexec

-- Grant all privileges
GRANT ALL PRIVILEGES ON DATABASE sheba_auth TO sheba;
GRANT ALL PRIVILEGES ON DATABASE sheba_core TO sheba;

-- Install pgcrypto and vector extensions in the core DB (requires superuser, run as postgres)
\connect sheba_core
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "vector";
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

\echo ''
\echo '✓ sheba_core database is ready.'
\echo '  Start the Core Server with:'
\echo '    SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/sheba_core'
\echo '    SPRING_DATASOURCE_USERNAME=sheba'
\echo '    SPRING_DATASOURCE_PASSWORD=sheba_pass'
