# Sheba Ledger Core Server — Startup Guide

## Root cause of the startup error you saw

```
Schema validation: missing table [audit_logs]
Database JDBC URL [jdbc:postgresql://localhost:5432/sheba_identity]
```

Three things were wrong:

| # | Problem | Fix applied |
|---|---------|-------------|
| 1 | **Wrong database** — `application.yml` defaulted to `sheba_identity`, and `DataSourceConfig` fell through to `sheba_identity/BSIS_PWD` | Default URL now points to `sheba_core`; `sheba_identity` removed from credential fallback list |
| 2 | **Flyway baseline trap** — `baseline-on-migrate: true` without `baseline-version: 0` caused Flyway to skip V1, so tables were never created | Added `baseline-version: 0` + `V0__baseline.sql` placeholder |
| 3 | **`ddl-auto: validate`** fails on a brand-new DB | Changed to `ddl-auto: update` so Hibernate creates/alters tables on first boot |

---

## Step 1 — Create the database (one-time)

Run as PostgreSQL superuser:

```bash
psql -U postgres -f setup-database.sql
```

Or manually:

```sql
CREATE USER sheba WITH PASSWORD 'sheba_pass';
CREATE DATABASE sheba_core OWNER sheba;
GRANT ALL PRIVILEGES ON DATABASE sheba_core TO sheba;
\connect sheba_core
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
```

---

## Step 2 — Set environment variables (choose one approach)

### Option A — Environment variables (recommended for production)

```bash
set SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/sheba_core
set SPRING_DATASOURCE_USERNAME=sheba
set SPRING_DATASOURCE_PASSWORD=sheba_pass
set IDENTITY_SERVER_URL=http://localhost:9000
```

### Africa's Talking sandbox settings

Use the official sandbox SDK settings from your Africa's Talking dashboard:

```bash
set AT_API_KEY=your-sandbox-api-key
set AT_USERNAME=sandbox
set AT_HOST_OVERRIDE=https://api.sandbox.africastalking.com
set AT_SENDER_ID=ShebaLedger
```

### Option B — JVM system properties

```bash
mvn spring-boot:run ^
  -Dspring-boot.run.jvmArguments="-Dspring.datasource.url=jdbc:postgresql://localhost:5432/sheba_core -Dspring.datasource.username=sheba -Dspring.datasource.password=sheba_pass"
```

### Option C — Edit `application.yml` directly

Change these lines (already fixed in this release):

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/sheba_core   # ← was sheba_identity
    username: sheba                                     # ← your DB user
    password: sheba_pass                                # ← your DB password
```

---

## Step 3 — Start the server

```bash
mvn spring-boot:run
```

This now uses the `local` profile by default, so the app starts with H2 and
does not require PostgreSQL, Redis, or Flyway to be running locally.

Expected startup output:

```
INFO  c.s.core.ShebaLedgerCoreApplication  : Starting ShebaLedgerCoreApplication
INFO  o.f.core.internal.command.DbValidate  : Successfully validated 2 migrations
INFO  o.f.core.internal.command.DbMigrate   : Current version of schema "public": V1
INFO  o.s.b.w.embedded.tomcat.TomcatWebServer : Tomcat started on port 8080
INFO  c.s.core.ShebaLedgerCoreApplication  : Started ShebaLedgerCoreApplication
```

Swagger UI → **http://localhost:8080/api/v1/swagger-ui.html**

---

## Step 4 — Get a JWT token (client credentials)

The Core Server is a Resource Server — it does not issue tokens itself.
Obtain a token through the Core Server proxy using the client-credentials grant:

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  | python -m json.tool
```

Copy the `access_token` value, then in Swagger UI click **Authorize**. Swagger now calls the
same-origin Core Server proxy, which forwards the request to the Identity Server:

1. Select the OAuth2 client-credentials flow for the Core Server API.
2. Swagger receives the access token from the Core Server proxy, which always uses the shared `superuser` / `vsla_slm` client credentials internally.

---

## Troubleshooting

### "Unable to obtain a JDBC connection"

- Make sure PostgreSQL is running on port 5432
- Make sure `sheba_core` database exists (`\l` in psql)
- Check credentials: `psql -U sheba -d sheba_core -h localhost`

### "Flyway found non-empty schema without schema history table"

```bash
# Drop and recreate the DB cleanly:
psql -U postgres -c "DROP DATABASE IF EXISTS sheba_core;"
psql -U postgres -f setup-database.sql
```

### "missing table [audit_logs]" (on upgrade from old version)

Flyway didn't run V1. Check:
1. `spring.flyway.baseline-version=0` is set ✓ (fixed in this release)
2. `spring.flyway.enabled=true` is set ✓
3. Flyway's `flyway_schema_history` table: `SELECT * FROM flyway_schema_history;`

If V1 shows as `BASELINE` instead of `SUCCESS`, run:
```bash
psql -U sheba -d sheba_core -c "DELETE FROM flyway_schema_history WHERE version = '0';"
# Then restart the app — it will re-apply V0 and run V1 fresh.
```

### Redis connection refused

The Core Server uses Redis for token caching. If Redis is not running, start it:

```bash
# Windows
redis-server

# Or disable Redis-dependent features in application.yml:
spring.data.redis.host: localhost   # ensure Redis is running
```

### "Could not resolve dependencies" for `com.africastalking:core:1.2.0`

This usually means Maven cached an old Africa's Talking artifact from a previous build.

```bash
# Force Maven to refresh dependencies and use the JitPack SDK configured in pom.xml
mvn -U -DskipTests compile
mvn -U -DskipTests spring-boot:run
```

If it still persists, delete the cached old artifact from your local Maven repository and rerun the commands above.

---

## What changed in this release (v1.0.1-fix)

| File | Change |
|------|--------|
| `application.yml` | Default DB URL → `sheba_core`; `ddl-auto` → `update`; Flyway `baseline-version: 0`; `repair-on-migrate: true` |
| `DataSourceConfig.java` | Removed `sheba_identity` from credential fallback; clearer error message |
| `pom.xml` | Replaced `itext-core` BOM with individual `kernel` + `layout` modules |
| `V0__baseline.sql` | New — Flyway baseline placeholder |
| `V1__initial_schema.sql` | Wrapped `CREATE EXTENSION` in `DO $$ ... EXCEPTION` blocks; added `HIGH` to FraudAlert severity CHECK |
| `setup-database.sql` | New — one-time DB provisioning script |
