# Sheba Ledger — Core Server

Spring Boot 4.0.4 · Java 21 or 25 · PostgreSQL 18 · Redis 8.6

The **Core Server** runs on **port 8080** and acts as an OAuth 2.1
**Resource Server**, delegating all token issuance and user management to the
**Identity Server** (port 9000).  Both servers share the same PostgreSQL
instance but use separate schemas / databases.

---

## Architecture Overview

```
Mobile App (Flutter)   ──► Core Server :8080  ◄── Identity Server :9000
Web Admin (Angular)    ──►      │                       │
USSD/SMS (Africa's Talking)     │                       │
                                ▼                       ▼
                          PostgreSQL (sheba_core)   PostgreSQL (sheba_auth)
                          Redis (session / cache)
```

### Shared OAuth client

| Field    | Value         |
|----------|---------------|
| client_id | `superuser`   |
| client_secret | `vsla_slm` |
| roles    | `SUPER_ADMIN`, `NGO_ADMIN`, `AUDITOR` |

The Core Server **never** issues tokens directly. It proxies the OAuth 2.1
client-credentials flow to the Identity Server and sends the resulting JWT in
the `Authorization` header on every protected request.

---

## Quick Start

### Prerequisites

| Tool | Minimum version                                  |
|------|--------------------------------------------------|
| Java | 25                                               |
| Maven | 3.9+                                             |
| PostgreSQL | 18+                                              |
| Redis | 8.6+                                             |
| Africa's Talking account | valid sandbox or production credentials required |

### 1. Create the database and start Redis

Ensure Redis is running (locally or via Docker):

```bash
docker run -d --name sheba-redis -p 6379:6379 redis:8.6-alpine
```

Create the PostgreSQL database:

```bash
# Use a secure password stored in .env or your shell environment
export POSTGRES_PASSWORD=your_secure_db_password
export DB_USER=sheba
export DB_NAME=sheba_core
```

```sql
CREATE DATABASE sheba_core;
CREATE USER sheba WITH PASSWORD 'your_secure_db_password';
GRANT ALL PRIVILEGES ON DATABASE sheba_core TO sheba;
```

### 2. Set environment variables (or edit `application.yml`)

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=sheba_core
export DB_USER=sheba
export DB_PASS=${POSTGRES_PASSWORD}

export REDIS_HOST=localhost
export REDIS_PORT=6379

# Identity Server (must be running first)
export IDENTITY_SERVER_URL=http://localhost:9000

# Africa's Talking
export AT_API_KEY=your-actual-sandbox-api-key
export AT_USERNAME=sandbox
export AT_HOST_OVERRIDE=https://api.sandbox.africastalking.com
export AT_SENDER_ID=

# Backup directory
export BACKUP_LOCAL_PATH=/var/backups/sheba-ledger

# Report temp dir
export REPORT_TEMP_DIR=/tmp/sheba-reports
```

### 3. Build and run

```bash
mvn spring-boot:run
```

By default the Core Server now boots with the `local` profile, which prefers
PostgreSQL when it is available and falls back to an in-memory H2 database if
the local PostgreSQL instance is unavailable. Flyway and Quartz remain disabled
for fast startup without PostgreSQL or Redis.

### 4. Swagger UI

Open **http://localhost:8080/api/v1/swagger-ui.html** in your browser.

Obtain a token through the Core Server proxy:

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  | jq .access_token
```

In Swagger UI, click **Authorize** and let it call the Core Server proxy. Use the shared
client credentials only, loaded from your environment or `.env` file:

- client_id: `superuser`
- client_secret: `${OAUTH_CLIENT_SECRET}`


---

## API Modules

### Reports & Compliance  `/api/v1/reports`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/summary` | Platform KPI summary |
| GET | `/group-performance` | Group savings, loans, consistency |
| GET | `/group-performance/export/excel` | Download as `.xlsx` |
| GET | `/loan-performance` | Repayment rate, default rate, outstanding |
| GET | `/member-insights` | Consistency ranking, top savers |
| GET | `/compliance` | NBE-ready compliance report |

### Synchronisation  `/api/v1/sync`

| Method | Path | Description |
|--------|------|-------------|
| GET  | `/status` | Current sync status & last timestamp |
| POST | `/manual` | Trigger manual sync |
| POST | `/ingest` | Device pushes delta payload |
| GET  | `/history` | Sync ID · Timestamp · Duration · Status · Records · Errors |
| GET  | `/{syncId}` | Single sync record |

### Backup & Restore  `/api/v1/backup`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/manual` | Trigger manual backup |
| POST | `/{backupId}/restore` | Restore from backup |
| DELETE | `/{backupId}` | Delete a backup record and its stored file |
| GET  | `/history` | Backup ID · Timestamp · Type · Size · Duration · Status · Location |
| GET  | `/{backupId}` | Single backup record |
| GET  | `/latest` | Most recent successful backup |
| GET  | `/schedule` | Current full backup time, incremental interval, retention, and max-backups |
| PUT  | `/schedule` | Update full backup time, incremental interval, retention, and max-backups (**SUPER_ADMIN only**) |

### Communication Hub  `/api/v1/communication`

| Method | Path | Description |
|--------|------|-------------|
| POST | `/sms/send` | Send SMS to phone numbers |
| POST | `/sms/broadcast/{groupId}` | Broadcast template to group |
| GET  | `/sms/templates` | List all templates |
| GET  | `/sms/templates/active` | List active templates only |
| GET  | `/sms/templates/active/{type}` | Get the active template for a type |
| POST | `/sms/templates` | Create new SMS template |
| PUT  | `/sms/templates/{id}` | Edit template |
| PATCH | `/sms/templates/{id}/activate` | Turn a template on |
| PATCH | `/sms/templates/{id}/deactivate` | Turn a template off |
| DELETE | `/sms/templates/{id}` | Delete template |
| POST | `/ussd/callback` | Africa's Talking USSD callback (no auth) |
| GET  | `/ussd/menus` | List USSD menu tree |
| POST | `/ussd/menus` | Create menu item |
| PUT  | `/ussd/menus/{id}` | Update menu item |

`POST /sms/send` accepts a JSON body with either a direct `message` or a `templateId` plus `templateVariables`.

```json
{
  "phoneNumbers": ["+251900000000"],
  "message": "Dear A, reminder: your meeting is scheduled for 11:30, Jan 14. Please bring your 50 ETB contribution. - Sheba Ledger",
  "templateId": "248bfa89-1a97-4553-870b-d2e2d482eeff",
  "templateVariables": {
    "memberName": "Amina"
  }
}
```

> If you pass malformed JSON, the API now returns `400 Bad Request` with a clear parsing message.

### Location Management  `/api/v1/locations`

| Method | Path | Description |
|--------|------|-------------|
| GET    | `/`        | List — Location Name · Region · Groups · Status · Actions |
| GET    | `/{id}`    | Single location |
| POST   | `/`        | Add location |
| PUT    | `/{id}`    | Edit location |
| DELETE | `/{id}`    | Delete location |

#### Create/Update payload

For `POST /api/v1/locations` and `PUT /api/v1/locations/{id}`, send only:

```json
{
  "tenantId": "91bc20ea-4f77-4abc-a4d0-eeb30f481b3",
  "status": "ACTIVE"
}
```

The backend uses `tenantId` to fetch `region`, `subcity`, `woreda`, `kebele`, `maxMembers`, `interestRate`, and `shareValue` from the Identity Server, then saves the location record.

### Fraud Monitoring  `/api/v1/fraud`

| Method | Path | Description |
|--------|------|-------------|
| GET  | `/dashboard` | Active alerts, critical count, 24 h trend |
| GET  | `/alerts` | Paginated alerts (filter by group, severity, active) |
| GET  | `/alerts/{alertId}` | Single alert |
| PATCH | `/alerts/{alertId}/resolve` | Resolve alert |
| PATCH | `/members/{memberId}/block` | Block account |
| PATCH | `/members/{memberId}/unblock` | Unblock account |

### Security & Audit  `/api/v1/security`

| Method | Path | Description |
|--------|------|-------------|
| GET  | `/summary` | Failed logins, revocations, chain integrity |
| GET  | `/events` | Security event stream |
| POST | `/token/introspect` | Token introspection via Identity Server |
| POST | `/sessions/revoke` | Revoke user sessions via Identity Server |
| GET  | `/audit-logs` | Immutable audit log with filters |
| GET  | `/audit-logs/integrity` | Verify SHA-256 hash chain |
| GET  | `/identity/users` | Users from Identity Server (proxy) |

---

## Fraud Detection Rules

| Rule | Trigger | Severity |
|------|---------|----------|
| Velocity Violation | > 10 transactions/hour | CRITICAL (auto-block) |
| Round Number Anomaly | Round amount deviates > 20% from average | MEDIUM |
| Unusual Withdrawal | Withdrawal > 3× avg savings | HIGH |
| Duplicate Transaction | Same txId already in ledger | HIGH |

---

## Scheduled Jobs

| Job | Schedule | Description |
|-----|----------|-------------|
| Auto Backup | Daily 02:00 UTC | `pg_dump` with SHA-256 checksum |
| Auto Sync | Every 15 minutes | Clears PENDING transactions |
| Overdue Loan Check | Daily 06:00 UTC | Updates ACTIVE → OVERDUE statuses |

---

## Security Model

```
Identity Server (port 9000)
  └─ issues JWT with roles claim
       └─ Core Server validates JWT (JWK-Set URI)
            └─ CoreJwtAuthenticationConverter maps roles → GrantedAuthority
                 ├─ ROLE_SUPER_ADMIN  → all endpoints
                 ├─ ROLE_NGO_ADMIN    → reports, sync, backup, communication, locations, fraud
                 ├─ ROLE_AUDITOR      → reports, security, audit-logs (read-only)
                 ├─ ROLE_SECRETARY    → sync ingest, location read
                 └─ ROLE_MEMBER       → location read, USSD
```

Fraud monitoring and security APIs span **both** servers:
- Token introspection and session revocation are **delegated** to the Identity Server via the `IdentityServerClient` (machine-to-machine client_credentials flow).
- Fraud alerts and audit logs are **stored** on the Core Server.

---

## Environment: Docker Compose

```yaml
version: "3.9"
services:
  postgres:
    image: ghcr.io/pgvector/pgvector:postgres18
    env_file:
      - .env
    environment:
      POSTGRES_USER: ${POSTGRES_USER:-sheba}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
      POSTGRES_MULTIPLE_DATABASES: "sheba_auth,sheba_core"
    ports: ["5432:5432"]
    volumes: ["pg_data:/var/lib/postgresql/data"]

  redis:
    image: redis:8.6-alpine
    ports: ["6379:6379"]

  identity-server:
    image: shebaledger/identity-server:latest
    ports: ["9000:9000"]
    env_file:
      - .env
    environment:
      DB_NAME: sheba_auth
      DB_USER: ${POSTGRES_USER:-sheba}
      DB_PASS: ${POSTGRES_PASSWORD}

  core-server:
    image: shebaledger/core-server:latest
    ports: ["8080:8080"]
    env_file:
      - .env
    environment:
      DB_NAME: sheba_core
      DB_USER: ${POSTGRES_USER:-sheba}
      DB_PASS: ${POSTGRES_PASSWORD}
      IDENTITY_SERVER_URL: http://identity-server:9000

volumes:
  pg_data:
```

---

## Team

| Name | ID |
|------|----|
| Gedion Negash | ATE/3206/13 |
| Henok Tilahun | ATE/2094/13 |

Advisor: **Mrs. Senait Desalegn**  
Department of Software Engineering · Addis Ababa University · 2026
