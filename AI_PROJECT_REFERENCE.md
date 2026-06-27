# Sheba Ledger — Master Project Reference (for AI / engineers)

> **Purpose.** This single file is a dense, faithful index of the entire Sheba Ledger
> platform across its **three repositories**. It is written so that an AI model (or a new
> engineer) can answer almost any structural question — "where does X live", "what calls
> what", "what are the endpoints / roles / claims / tables" — **without re-reading the
> source tree file-by-file**. When a question needs exact line-level logic, this file tells
> you which file and roughly which area to open.
>
> **Last derived:** 2026-06-26, from a full sweep of the three repos.
> **Maintenance:** when you change a shared contract (JWT claims, role names, OAuth creds,
> the `/locations` payload, the sync/ingest payload, port/context-path), update the
> **Cross-Repo Contracts** and **Known Inconsistencies** sections — those are the parts most
> likely to drift.

---

## 0. The 30-second model

Sheba Ledger is a **VSLA (Village Savings & Loan Association) / microfinance platform for
Ethiopia**, built as an Addis Ababa University Software Engineering capstone (2026) by
**Henok Tilahun (ATE/2094/13)** and **Gedion Negash (ATE/3206/13)**, advised by
**Mrs. Senait Desalegn**. GitHub owner of all three remotes: **Henok7337**.

Three repos, normally cloned side-by-side. In this Codespace the other two are **nested
inside the backend working dir**:

| # | Repo / folder | Role | Stack | Port | Context-path | DB |
|---|---|---|---|---|---|---|
| 1 | `Sheba-Leger-Backend` (root) | **Core Server** — business domain + AI/fraud/sync/reports | Spring Boot 4.0.6, Java 25, **Maven** | 8080 | `/api` | `sheba_core` (Postgres) |
| 2 | `Sheba-Ledger-Microfinance-App` (nested) | **Identity Server** — auth, tenants, users, roles, elections, credit scoring, Fayda | Spring Boot 4.0.6, Java 25, **Gradle** | 9000 | `/api/v1` | `sheba_identity` / `sheba_auth` (Postgres) |
| 3 | `Sheba-Ledger-Flutter-Mobile-App` (nested) | **Mobile client** (offline-first) | Flutter/Dart SDK `^3.11.1` | — | — | Drift/SQLite (local) |

> ⚠️ The backend repo also contains a top-level `flutter/` directory — **that is the Flutter
> SDK source** (engine/, packages/, third_party/), *not* the mobile app. Ignore it for
> application logic. The mobile app is repo #3.

**Golden rule of this system:** the **Core Server never issues tokens.** All identity,
tokens, users, tenants, roles, OTP, elections, and credit scoring live on the **Identity
Server**. The Core Server is an **OAuth2.1 Resource Server** that validates tokens and owns
the *operational ledger* (groups, members, meetings, loans, transactions, fraud, sync,
backup, reports, chatbot).

**Shared OAuth client (all three):** `client_id = superuser`, `client_secret = vsla_slm`.

---

## 1. Topology & request flow

```
                         ┌───────────────────────────┐
 Flutter app  ─ tokens ─▶│  Identity Server  :9000    │  /api/v1
 (2 base URLs)           │  (issues JWT, OTP, tenants,│
        │                │   roles, elections, Fayda, │──┐ M2M client_credentials
        │ everything     │   credit scoring)          │  │ (pushes locations / audit /
        │ else           └───────────────────────────┘  │  approvals to Core)
        ▼                         ▲                       ▼
 ┌───────────────────────────┐    │  validates JWT   ┌───────────────────┐
 │  Core Server  :8080        │────┘  (introspect /  │  PostgreSQL        │
 │  /api  (resource server)   │       JWKS)          │  sheba_core +      │
 │  groups, meetings, loans,  │                      │  sheba_identity    │
 │  txns, fraud, sync, backup,│   Redis (cache)      │  + pgvector        │
 │  reports, chatbot (RAG)    │   Ollama (LLM)       └───────────────────┘
 └───────────────────────────┘
        ▲
 USSD/SMS (Africa's Talking) ─▶ Core /v1/communication/ussd/callback
 Chapa webhook ─────────────▶ Core /v1/integration/chapa/webhook
```

**Auth handshake (typical mobile request to Core):**
1. App logs in against Identity `/api/v1/auth/login` → gets `{accessToken, refreshToken, tokenVersion, user}` (custom JJWT HS256 JWT).
2. App attaches `Authorization: Bearer <jwt>` to Core requests.
3. Core's `IdentityBearerAuthenticationFilter` extracts the token (also accepts `X-Forwarded-Authorization` and `X-Identity-Token`), calls `IdentityOpaqueTokenIntrospector` (introspect against Identity, cached), builds a Spring `Jwt`, and sets the `SecurityContext`.
4. `CoreJwtAuthenticationConverter` maps the `roles`/`role` claim → `ROLE_*` authorities.
5. `@PreAuthorize` on the controller method enforces access.

---

## 2. CORE SERVER (`Sheba-Leger-Backend`) — deep map

**Entry point:** `com.shebaledger.core.ShebaLedgerCoreApplication`.
**Build:** `pom.xml` (Spring Boot 4.0.6 parent, Java 25 enforced via maven-enforcer).
**Run:** `mvn spring-boot:run` (default profile `local`), `run.sh`, or Docker.

### 2.1 Key dependencies (what capabilities exist)
- Web + WebFlux (Core uses both MVC controllers and reactive `WebClient`/SSE for chatbot).
- Security + **oauth2-resource-server** + **oauth2-client** (M2M client_credentials).
- Data JPA + **PostgreSQL** (prod) / **H2** file DB (local profile, `./data/sheba_core`).
- **Flyway** (`db/migration`, V0…V23) — disabled in `local`, enabled in prod.
- **Redis** + Spring Cache + **Caffeine** (token cache / introspection cache).
- **Quartz** (scheduled jobs; disabled in local).
- **Resilience4j** (circuit breakers around Identity calls).
- **Apache POI** (Excel) + **iText 8** (PDF) → reports/exports.
- **Africa's Talking** Java SDK (SMS + USSD).
- **XGBoost4j** + **commons-math3** (fraud ML + Benford's Law).
- **Spring AI 1.0.0-M3** + **pgvector** + **Ollama** (RAG chatbot; disabled in local).
- **Jasypt** (encrypted properties), **MapStruct** + **Lombok** (mappers/boilerplate).

### 2.2 Package layout (`src/main/java/com/shebaledger/`)
- `core/` — the main app:
  - `config/` — `SecurityConfig`, `AppConfig`, `AsyncConfig`, `CommunicationConfig`, `DataSourceConfig`, `FraudDetectionConfig`, `H2DbInitializer`, `OpenApiConfig`, `RedisConfig`, `ReactorSecurityContextConfig`, `ResilienceConfig`.
  - `security/` — `IdentityBearerAuthenticationFilter`, `IdentityOpaqueTokenIntrospector`, `CoreJwtAuthenticationConverter`, `IdentityServerClient` (M2M caller), `TokenCacheService`, `SecurityMetricsService`.
  - `controller/` — 18 controllers (see §2.4).
  - `service/` — ~30 services (see §2.5).
  - `entity/` — 25 JPA entities (see §2.6).
  - `repository/` — 23 Spring Data repos.
  - `dto/request|response/` — request/response records.
  - `scheduler/` — `ScheduledJobs`, `ChapaFallbackJob`.
  - `chatbot/` — RAG assistant (config/, controller/, service/, functions/).
  - `i18n/` — DB-backed multilingual message source (en/am/om/ti).
  - `integration/payment/chapa/` — Chapa adapter, signature verifier, webhook, DTOs.
  - `financial/service/` — `FinancialIntelligenceService`.
  - `model/` — `FraudAssessment`.
- `fraud_detection/` — separate fraud subsystem (engine/, client/, service/, controller/).
- `org.springframework.boot.autoconfigure...` — **two patched Spring auto-config classes**
  (`RestClientAutoConfiguration`, `WebClientAutoConfiguration`) shadowed locally to work
  around a Boot 4 milestone issue. Don't "clean these up" without understanding why.
- `com.africastalking.sms.Recipient` — a shadowed/patched class from the AT SDK.

### 2.3 Security configuration (`core/config/SecurityConfig.java`)
- `@EnableWebSecurity` + `@EnableMethodSecurity`; **stateless**, CSRF disabled, strict
  security headers (HSTS, CSP, frame-deny, referrer-policy, permissions-policy).
- **Public (permitAll):** swagger/api-docs, `actuator/health|info`, `POST /v1/auth/token`,
  USSD callback (`/v1/communication/ussd/callback`), and **all** `/v1/chatbot/**`.
- Everything else `authenticated()`.
- Custom filter `IdentityBearerAuthenticationFilter` runs before
  `UsernamePasswordAuthenticationFilter`; it is registered with `setEnabled(false)` on the
  `FilterRegistrationBean` so Spring Boot doesn't *also* run it outside the chain (a
  double-execution bug pattern that recurs in both servers).
- CORS: origins from `cors.allowed-origins`; `allowCredentials` auto-disabled when a
  wildcard origin is present; always injects `Authorization, X-Identity-Token,
  X-Forwarded-Authorization` into allowed headers.

> Note: although `pom.xml` includes oauth2-resource-server and `application.yml` configures
> a `jwk-set-uri`, **runtime auth is done by the custom introspection filter**, not the
> built-in resource-server JWT decoder. `identity-server.allow-unverified-jwt-fallback:true`
> permits a degraded path.

### 2.4 Core REST API surface (all paths below are **after** context-path `/api`)

Roles referenced here are **Core-side** Spring role names (`ROLE_*`): `SUPER_ADMIN`,
`NGO_ADMIN`, `AUDITOR`, `TREASURER`, `SECRETARY`, `MEMBER`. (See §6 for the role-name
mismatch with Identity.)

**`AuthController` `/v1/auth`** — `POST /token` (public): proxies OAuth2 client_credentials
to Identity, returns access token.

**`GroupController` `/v1/groups`** — `POST` create; `GET /{id}`; `GET` list; `GET /status/{status}`; `GET /location/{locationId}`; `GET /tenant/{tenantId}`.

**`GroupAnalyticsController` `/v1/groups`** (roles: SUPER_ADMIN/NGO_ADMIN/TREASURER/SECRETARY/AUDITOR) — `GET /{groupId}/total-contributions`, `/total-loans`, `/shareouts`, `/loans/members`.

**`MeetingManagementController` `/v1/meetings`** — the VSLA meeting lifecycle:
`POST /start`; `GET /available`; `GET /closed`; `PUT /{meetingId}`;
contributions `GET|POST /{meetingId}/contributions` (+ `/total`);
`GET /{meetingId}/shareout`, `POST /{meetingId}/shareout/initiate`;
`GET|POST /{meetingId}/collected-today`;
attendance `GET|POST /{meetingId}/attendance`;
loans `GET /{meetingId}/loans/processed|analytics`, `POST /{meetingId}/loans/process`;
`GET /{meetingId}/accordion`; `POST /{meetingId}/close`; `POST /{meetingId}/cancel`;
`DELETE /{meetingId}`. (start/edit/attendance/close/cancel = SECRETARY+admin; loan process
= TREASURER+admin; reads = all operational roles.)

**`LoanAgreementController` `/v1/loans/{loanId}/documents`** — loan document store
(agreement + home-plan): list, get, `GET .../download`, `POST/PUT` (multipart),
`DELETE`. Guarded by a shared `DOCUMENT_MANAGER_ROLES` constant.

**`ReportController` `/v1/reports`** (SUPER_ADMIN/NGO_ADMIN/AUDITOR) — `GET /summary`,
`/ledger-summary`, `/group-performance`, `/regional-distribution`, `/loan-performance`,
`/filters/options`, `/financial-summary`, `/audit-log`, `/audit-log/{logId}`,
`/defaulter-report`, `/share-out-document`, `/export/{format}` (Excel/PDF via POI/iText).

**`FinancialIntelligenceController` `/v1/financial-intelligence`** (SUPER_ADMIN/NGO_ADMIN/AUDITOR) — `/group-performance`, `/loan-performance`, `/member-insights`.

**`FraudController` `/v1/fraud`** — `GET /dashboard`, `/alerts`, `/alerts/{alertId}`;
`PATCH /alerts/{alertId}/resolve`; `PATCH /members/{memberId}/block|unblock`.

**`FraudRuleController` `/v1/fraud/rules`** — CRUD on fraud rules; `GET` (read = +AUDITOR),
`POST` (SUPER_ADMIN only), `PUT /{id}`, `PATCH /{id}/toggle`.

**`AIModelDashboardController` `/v1/fraud/ai-status`** (fraud_detection pkg) — `GET` model
status; `GET /uncertainty-queue`; `POST /feedback/{alertId}` (active-learning labels);
`GET /performance`.

**`LocationController` `/v1/locations`** — `GET` list/`{id}`/`tenant/{tenantId}` (read open
to MEMBER+); `POST`/`PUT`/`DELETE` (SUPER_ADMIN/NGO_ADMIN). **Important contract:** create/
update payload is just `{tenantId, status}` — Core fetches region/subcity/woreda/kebele/
maxMembers/interestRate/shareValue from Identity via `IdentityServerClient`.

**`HubControllers` (multiple `@RestController` in one file):**
- `/v1/communication` — SMS send/inbox/history/broadcast, SMS templates CRUD + activate/
  deactivate + master-notifications; USSD callback (public) + USSD menus CRUD.
- `/v1/security` — `/summary`, `/events`, `POST /token/introspect`, `POST /token/share`,
  `POST /sessions/revoke`, `/audit-logs`, `/audit-logs/integrity` (SHA-256 chain verify),
  `/identity/users` (proxy to Identity), `POST /events/report`.

**`InfraControllers` (two controllers in one file):**
- `/v1/sync` — `GET /status`, `POST /manual`, `POST /ingest` (device delta push),
  `GET /history`, `GET /{syncId}`.
- `/v1/backup` — `POST /manual`, `POST /{backupId}/restore` (SUPER_ADMIN), `DELETE /{backupId}`
  (SUPER_ADMIN), `GET /history|/{backupId}|/latest`, `GET|PUT /schedule` (PUT = SUPER_ADMIN).

**`ProfileController` `/v1/profile`** — `GET|POST|DELETE /image` (authenticated). Upload is
hardened against CWE-434 (see §2.5 `ProfileImageService`).

**`NotificationController` `/v1/notifications`** — `GET`, `GET|PUT /preferences`,
`GET /preferences/catalog` (authenticated).

**`SuperAdminController` `/v1/admin`** — `GET /overview`, `GET /loans/cross-tenant`.

**`ScoringDataController` `/v1`** — data feed for Identity's credit scoring engine:
`GET /savings/summary`, `GET /loans/repayment-rate`, `GET /attendance/rate`,
`POST /scoring/factors`, `POST /members/{identityUserId}/consistency-score`.

**`ChatbotController` `/v1/chatbot`** (public per SecurityConfig) — `POST /ask`,
`GET /stream` (SSE), `GET /history`, `POST /admin/ingest` (SUPER_ADMIN/NGO_ADMIN — RAG
knowledge ingestion), `POST /stream` (SSE), `GET /health`.

**`ChapaWebhookController` `/v1/integration/chapa`** — `POST /webhook` (HMAC-verified).

**`TranslationTestController` `/api/v1/test/i18n`** — i18n resolve/override/validate/cache.

### 2.5 Core services (what the business logic does)
- **`MeetingManagementService`** — orchestrates the meeting lifecycle, attendance,
  contributions, shareout, in-meeting loan processing.
- **`FraudService`** + `fraud_detection/engine/TransactionEvaluationEngine` — the fraud
  pipeline (see §2.7). `FraudFeedbackService` records analyst labels for active learning.
- **`GraphAnalysisService`** — collusion / clique detection across members (returns
  `CliqueProjection`).
- **`SyncService` / `SyncWorkerService` / `SyncIntegrityService`** — offline-first delta
  ingest, conflict handling, checksum integrity; `SyncRecord` audit rows.
- **`BackupService`** — `pg_dump` full/incremental backups, SHA-256 checksum, restore,
  retention pruning. Scheduled via `ScheduledJobs`.
- **`CommunicationService`** — Africa's Talking SMS send/broadcast, template rendering,
  `SmsSendRecord` logging, USSD menu serving.
- **`ReportService`** — Excel (POI) + PDF (iText) report generation; ledger/defaulter/
  share-out/compliance reports.
- **`AuditService`** — immutable audit log with **SHA-256 hash chain** (each row's checksum
  links to the prior → tamper-evident).
- **`LocationService`** — location records; pulls financial/region data from Identity.
- **`ProfileImageService` / `LoanDocumentService`** — file storage hardened against
  CWE-434: content-type + extension allowlist, magic-byte sniffing, path-traversal guard,
  atomic temp-file writes (this was the recent security focus — see `migration-progress.md`).
- **`XGBoostModelService` / `ModelTrainingService`** — load/score/retrain the fraud model
  (`resources/models/sheba_fraud_model.json`). `fraud_detection/service/ModelDriftMonitorService`
  + `ModelMemoryManager` + `BenfordAnalysisService` support drift/Benford analytics.
- **`ScoringDataService`** — exposes savings/repayment/attendance aggregates to Identity's
  scoring engine.
- **`GroupAnalyticsService` / `RegionalDistributionService` / `FinancialIntelligenceService`**
  — analytics/aggregation.
- **`NotificationPreferenceService`**, **`SecurityService`**, **`PaymentProcessingService`**
  (Chapa orchestration).

### 2.6 Core data model (JPA entities → tables)
Money is `BigDecimal`; ids are mostly `UUID`; timestamps `Instant`.

| Entity | Table | Notable fields |
|---|---|---|
| `VSLAGroup` | `vsla_groups` | groupName, shareValue, interestRate, totalCapital, status, `Location`, `List<Member>` |
| `Member` | `members` | `identityUserId` (link to Identity user), fullName, phone, consistencyScore, totalSavings, totalShares, status, preferredLanguage, group, loans |
| `Loan` | `loans` | member, **meeting**, principal, interestAccrued, amountRepaid, dueDate, status(PENDING/…/OVERDUE), riskScore, riskJustification |
| `LoanDocument` | (loan_documents) | loanId, documentType(AGREEMENT/HOME_PLAN), storageKey, fileName, contentType |
| `Transaction` | `transactions` | member, group, meeting, amount, type, syncStatus, **checksum**, originDevice, transactionTimestamp |
| `Meeting` | `meetings` | group, status, startedBy, scheduledAt/startedAt/closedAt, confirmationMessage |
| `MeetingAttendance` | `meeting_attendance` | meeting, member, status, markedBy (unique meeting+member) |
| `MeetingContribution` | `meeting_contributions` | meeting, member, amount, shares |
| `Location` | `locations` | tenantId, region, subcity, woreda, kebele, maximumMembers, interestRate, shareValue, status |
| `FraudAlert` | `fraud_alerts` | member, group, transaction, severity, alertType, isActive, ruleId, riskScore, justification, evidenceData(JSON), **confirmedFraud** (null/true/false → active-learning label), feedback* |
| `FraudRule` | `fraud_rules` | tenantId, ruleName, category, thresholdValue, riskLevel, logicParameters, version |
| `ShadowEvaluationResult` | `shadow_evaluation_results` | txn, member, group, modelVersion, riskScore, wouldAlert, severity, alertType, evaluationDetails(JSON), processingTimeMs |
| `RiskProfile` | `member_risk_profiles` | member, tenantId, lastIdentityVerification, primaryDeviceId, lastRiskAssessment |
| `AuditLog` | `audit_logs` | actorId/Name, action, entityType, entityId, preValue, postValue, **checksum** (hash chain), ip, deviceId, eventTimestamp |
| `SyncRecord` | `sync_records` | triggerType(MANUAL/AUTO/DEVICE_PUSH/SCHEDULED), status, recordsSent/Received, conflictsDetected, errorsEncountered, vslaGroup, initiatorDevice |
| `BackupRecord` | `backup_records` | type(FULL/INCREMENTAL), status, startedAt/completedAt, durationMs, sizeBytes, storageLocation, **checksum** |
| `SmsTemplate` | `sms_templates` | templateName, type, body, active, description |
| `SmsSendRecord` | `sms_send_records` | actorId, templateId/Name/Type, recipientCount, recipientNumbersJson, renderedMessage, providerResponse, status |
| `UssdMenu` | `ussd_menus` | menuKey, menuCode, displayText, active, sortOrder, parentMenuKey |
| `NotificationPreference` | `notification_preferences` | memberId, email/sms/fraud/weeklySummary booleans |
| `RegionalDistributionSnapshot` | `regional_distribution_snapshots` | region, groupCount, totalCapital, totalCapitalPercentage |
| `ChatHistory` | `chat_history` | conversationId(=memberId), messageType(USER/ASSISTANT/SYSTEM), content |
| `ChatAuditLog` | `chat_audit_logs` | conversationId, memberId, functionName, request/responsePayload |
| `MemberProfileImage` | `member_profile_images` | memberId, fileName, contentType, originalFilename |
| `TranslationMessage` | (i18n) | DB-backed override of message bundles |

**Migrations:** `src/main/resources/db/migration/V0…V23` (baseline, member profile images,
chat history + pgvector enable/index, meetings + FKs, SMS records, shadow eval, fraud alert
constraints, locations normalization, regional snapshots, **seed default fraud rules (V15)**,
loan documents, multilingual + translation_messages, audit_logs, member consistency default,
meeting_id on loans, fraud rules repair).

### 2.7 Fraud detection engine (`fraud_detection/`)
A **filter-chain** pipeline (`TransactionEvaluationEngine` runs `RuleFilter`s over an
`EvaluationContext`, mapped by `FraudDataMapper`):
1. `AttendanceGateFilter` — gate on meeting attendance plausibility.
2. `VelocityFilter` — > N transactions/hour (config `fraud.velocity-limit`, default 10 → CRITICAL/auto-block).
3. `BenfordLawFilter` — first-digit distribution anomaly (`commons-math3`, `BenfordAnalysisService`).
4. `XGBoostFilter` — ML risk score from `XGBoostModelService` (`sheba_fraud_model.json`).
Rules also include round-number anomaly (`fraud.round-number-threshold` 0.20), unusual
withdrawal (>3× avg savings), duplicate-txn. Score ≥ `fraud.auto-block-score` (80) → block.
**Active learning:** analyst feedback on alerts (`confirmedFraud`) feeds `ModelTrainingService`;
`ModelDriftMonitorService` watches drift; `ShadowEvaluationResult` records shadow-model runs.
The `fraud_detection/client/*` Local* classes are **in-process stubs** of cross-service
clients (so the engine runs without remote calls); `FinancialCoreClient` / `IdentityServiceClient`
are Feign-style interfaces with `*Fallback` resilience.

### 2.8 Chatbot (RAG, `core/chatbot/`)
Spring AI + Ollama (`llama3.1`, embeddings `nomic-embed-text`) + pgvector store.
`ShebaChatService` = chat orchestration; `KnowledgeIngestionService` ingests the VSLA manual
PDF (`resources/docs/Shebabot Master RAG Knowledge Base.pdf`) into the vector store;
`PersistentChatMemory` persists turns in `chat_history`; `MemberFinancialFunctions` exposes
tool-calls (`getMemberBalance`, `getLoanStatus`, `getCreditScoreExplanation`) scoped to the
caller's `memberId`. System prompt (in `application.yml` `sheba.ai.system-prompt`) localizes
to Amharic/Afaan Oromo/Tigrinya/English. In `local` profile AI is **disabled**
(`SpringAiFallbackConfig`, `NoOpVectorStoreConfiguration`, `ChatbotInitializer` no-op).

### 2.9 Scheduled jobs (`scheduler/`, Quartz; disabled in local)
- Auto backup — daily 02:00 UTC (`backup.schedule.cron`).
- Incremental backup — every 12h.
- Auto sync — every 15 min (`sync.auto.cron`) clears PENDING transactions.
- Overdue loan check — daily 06:00 UTC (ACTIVE → OVERDUE).
- Chat history cleanup — `chatbot.history.cleanup-cron` (retain 30d).
- `ChapaFallbackJob` — reconciles Chapa payments whose webhook never arrived.

### 2.10 Config & profiles (`resources/application*.yml`)
- `application.yml` (default `local`) — Postgres `sheba_core`, Redis, Ollama, pgvector,
  Flyway (baseline-on-migrate, **repair-on-migrate**), OAuth2 resource server `jwk-set-uri`
  pointing at Identity, Chapa, Africa's Talking (sandbox key checked in), backup/sync/fraud/
  reports/chatbot tunables, the ShebaBot system prompt.
- `application-local.yml` — **H2 file DB** (`./data/sheba_core`, PostgreSQL mode), Flyway/
  Quartz/Redis-health/AI all **disabled**, verbose logging. This is the "just boots" profile.
- `application-prod.yml` — enforces Postgres, Redis SSL, disables swagger, locks CORS.
- `setup-database.sql`, `setup-env.sh` (Java 25 home), `docker-compose.yml` (postgres
  `ankane/pgvector`, ollama self-bootstrapping, redis, identity-server, core-server),
  `Dockerfile` (temurin 25, multi-stage, non-root `sheba` user).

---

## 3. IDENTITY SERVER (`Sheba-Ledger-Microfinance-App`) — deep map

**Entry point:** `com.shebaledger.ShebaLedgerMicrofinanceApplication`.
**Build:** `build.gradle` (Boot 4.0.6, Spring Cloud 2025.0.0 + OpenFeign, **JJWT 0.12.6**,
BouncyCastle, Java 25). **Custom JWT, NOT Spring Authorization Server.**
**Context-path `/api/v1`, port 9000.** DB default `sheba_identity` (compose uses `sheba_auth`).

### 3.1 Package layout (`src/main/java/com/shebaledger/`)
- `identity/` — the core IAM:
  - `controller/` — Auth, AdminAuth, OAuth2Token, User, Tenant, Role, Approval,
    LockBoxApproval, TokenShare, Audit, Recaptcha.
  - `service/` — Auth, AdminAuth, Otp, RefreshToken, User, Tenant, Role(Access),
    Approval, LockBoxApproval, AccountRestriction, Recaptcha, TokenSyncScheduler.
  - `security/` — `JwtService` (issue/validate HS256 + tokenVersion), `JwtAuthenticationFilter`,
    `DoubleBarrierTokenFilter`, `OAuth2JwtGenerator`, `OAuth2TokenStore`,
    `ShebaUserDetailsService`, `PhoneNumberValidator`.
  - `multitenancy/` — `TenantContext` (ThreadLocal), `TenantResolutionFilter` (`X-Tenant-ID`).
  - `entity/`, `repository/`, `enums/`, `dto/request|response/`, `exception/`, `converter/`.
  - `election/` — full elections subsystem (entities, repos, service, controller, DTOs).
  - `integration/` — `CoreServerIntegrationService` + clients that push to Core
    (`CoreServerLocationClient`, `CoreAuditClient`, `CoreApprovalClient`, `CoreServerTokenClient`),
    and **`fayda/`** (Ethiopia National ID KYC).
  - `audit/` — `AuditService` + `AuditForwardingService` (forwards to Core).
  - `config/` — `SecurityConfig`, `DataInitializer` (seeds roles + SYSTEM tenant + superuser),
    `IdentityServerClient`, `CoreServerIntegrationConfig`, `OpenApiConfig`, `JacksonConfig`.
- `core/audit/` — receives audit logs **from** Core (`CoreAuditLogController` `/core/audit-logs`).
- `credit_scoring/` — credit scoring engine (controller `/scoring`, `ScoringService`,
  `ScoringScheduler`, weights config, Feign clients to Core for financial data).
- `common/` — `BaseEntity` (audit metadata via `AuditMetadataListener`), shared exception
  handler, Jackson config.

### 3.2 Security (`identity/config/SecurityConfig.java`)
- Stateless, BCrypt(strength 12), `DaoAuthenticationProvider`.
- Filter order: `TenantResolutionFilter` → `JwtAuthenticationFilter` → (after)
  `DoubleBarrierTokenFilter`. All three are `@Component`s **disabled** as auto-registered
  beans (`FilterRegistrationBean.setEnabled(false)`) to avoid double execution — same pattern
  as Core. The comment in the file explains the 403 bug this prevents.
- **Public:** `/admin/auth/**`, `/auth/**`, `/tenants/register`, `/tenants/generate-code`,
  `/elections/*/results`, `/actuator/health`, `/roles/**`, swagger, **`/oauth2/**`**.
- `/tenants/*/location` → SUPERUSER; `/audit/**` → SUPERUSER/NGO_ADMIN/EXTERNAL_AUDITOR;
  `/admin/restrictions/**`,`/admin/fraud/**` → SUPERUSER/NGO_ADMIN; `/scoring/**` authenticated;
  `/chairperson|treasurer|secretary/**` → respective role + SUPERUSER.

### 3.3 JWT & session model (`security/JwtService.java`)
- HS256, secret from `sheba.security.jwt.secret` (256-bit default checked into
  `application.yaml` — **change in prod**).
- **Access token TTL 24h** (`access-token-expiry-ms: 86400000`), **refresh 7d**.
- Claims: `sub = phoneNumber`, `userId`, `tenantId`, `role` (single role name), **`v` = tokenVersion**.
- **Session revocation = tokenVersion bump.** `isTokenValid` requires `v` in token to equal
  `user.tokenVersion`. Logout increments `tokenVersion` → all old tokens instantly invalid
  with **no blocklist / no DB row per token**. (This is the contract the Flutter
  `AuthResponse.tokenVersion` and Core's introspection both depend on.)
- `parseTokenAllowExpired` supports refresh of just-expired tokens.

### 3.4 OAuth2 (custom) — `OAuth2TokenController` `/oauth2`
Hand-rolled OAuth2-ish endpoints (`/oauth2/token`, `/oauth2/introspect`, etc.) backed by
`OAuth2JwtGenerator` + `OAuth2TokenStore` + `OAuth2ClientSession` entity (tracks `currentJti`).
This is what Core calls for **client_credentials** (`superuser`/`vsla_slm`) and **introspection**.

### 3.5 Identity REST API (paths after context-path `/api/v1`)
Roles here are **Identity-side**: `SUPERUSER, NGO_ADMIN, EXTERNAL_AUDITOR, COMPLIANCE_OFFICER,
CHAIRPERSON, TREASURER, SECRETARY, MEMBER`.

**`AuthController` `/auth`** — `POST /otp/request`, `GET /otp/list` (SUPERUSER/NGO_ADMIN),
`POST /register`, `POST /login`, `POST /refresh`, `POST /logout`.
**`AdminAuthController` `/admin/auth`** — `POST /login` (JSON and form-encoded variants).
**`OAuth2TokenController` `/oauth2`** — token / introspect / (revoke) endpoints (public).
**`RecaptchaController` `/auth/recaptcha`** — `POST /verify` (reCAPTCHA v2/v3).
**`UserController` `/users`** — `GET /me`, `PUT /me/password`, `POST` create (NGO_ADMIN),
`GET` list, `GET /risk-watch` (CHAIRPERSON/NGO_ADMIN), `GET /{id}`, `PUT /{id}/status`,
`DELETE /{id}`, `GET /all`, `GET /export`, `GET /validate`.
**`TenantController` `/tenants`** — `GET /generate-code` (public), `POST /register` (public →
NGO_ADMIN gate), `PUT /{tenantId}`, `PATCH /{tenantId}/location` (SUPERUSER), `GET /{tenantId}`,
`GET /code/{groupCode}`, `GET` list, `GET /{tenantId}/users`, `DELETE /{tenantId}`. On
create/update it **pushes location to Core** (`CoreServerLocationClient` → Core `/locations`).
**`RoleController` `/roles`** — `GET` list, `/permissions`, `/matrix`, `/{id}`; `POST`, `PUT /{id}`,
`PUT /{id}/permissions` (write `@PreAuthorize` currently **commented out**), `DELETE /{id}`.
**`ApprovalController` `/approvals`** + **`LockBoxApprovalController` `/lock-box-approvals`** —
multi-party "double-barrier" sign-off for high-risk actions; LockBox collects Secretary +
Chairperson + Treasurer signature hashes before `isBarrierCleared`.
**`TokenShareController` `/token/share`** — share/refresh service tokens with Core (M2M).
**`AuditController` `/audit`** — tenant audit logs, integrity check, system logs, push-to-core.
**`CoreAuditLogController` `/core/audit-logs`** (core.audit pkg) — *receives* Core's audit logs.
**`ElectionController` `/elections`** — create, list (tenant/all), `GET /{id}`, `/{id}/ballot`,
lifecycle `start-nomination | open-voting | close`, candidates CRUD, vote-codes issue/list,
`POST /{id}/votes` (cast), `/{id}/history`, `/{id}/results` (public). Positions: CHAIRPERSON/
SECRETARY/TREASURER. Anonymous ballots via one-time `ElectionVoteCode`.
**`CreditScoringController` `/scoring`** (credit_scoring pkg) — `POST /calculate`, `GET /all`,
`GET /history/{id}`, `GET /summary/{id}` (SUPERUSER/NGO_ADMIN/CHAIRPERSON).
**`FaydaIntegrationController` `/api/v1/fayda`** (note: hard-coded full path) — `POST /request-otp`,
`/verify-registration`, `/sync-account`. Fayda is in **mock mode** (`fayda.mock-mode: true`).

### 3.6 Identity data model (entities → tables; all `UUID` ids, `BaseEntity` audit cols)
- `User` (`users`) — tenant, phoneNumber (login id), fullName, passwordHash, email,
  nationalId, **fanNumber** (Fayda) + fanExpiresAt, **roleName** (single) + `roles` Set,
  digitalKeyHash, lockedUntil, lastLoginAt, restrictionType/reasonCode, **tokenVersion**,
  status; implements `UserDetails`.
- `Tenant` (`tenants`) = a VSLA group — groupName, **groupCode**, region/subcity/woreda/kebele,
  ngoSponsor, contactPhone, shareValue, interestRate, maxMembers, status. *(This is the
  source of truth for the location/financial data Core pulls.)*
- `Role` (`roles`) — name, display, description, and **four permission Sets** (userManagement,
  groupManagement, financialOperations, systemAdministration) stored via
  `StringSetJsonConverter`.
- `Permission`, `RefreshToken` (hashed, device/ip, expiresAt), `OtpVerification`
  (otpHash + **otpCodePlain** + purpose + 5-min expiry), `OAuth2ClientSession` (jti tracking),
  `AccountRestriction`, `IdentityAuditLog` (action, actor/target, checksum, detailMap),
  `LockBoxApproval` (3 officer signature blocks + completedAt).
- Elections: `Election`, `ElectionCandidate`, `ElectionVoteCode`, `ElectionBallot`
  (chairperson/secretary/treasurer candidate refs + voteCode + castAt).
- `credit_scoring.CreditScoreHistory` — scoring runs (band POOR/FAIR/GOOD/EXCELLENT).

### 3.7 Migrations (`resources/db/migration/V1…V22`)
IAM + multitenancy (V1), audit subsystem (V2), oauth2 client sessions (V3),
risk management (V5), fan_number/national_id (V6/V7/V8), role renames
(V9 ngo_admin→superuser display), creator audit (V10), lock box approvals (V11),
roles uuid + compliance_officer role allow (V12/V13/V14), subcity (V15),
public_user_id (V16/V17/V18), credit score history schema (V19/V20), core_audit_logs (V21),
**otp plaintext (V22)**. Note duplicate-versioned files (two V19, two V20) — a known
migration-hygiene smell. `src/main/entity/V2__users.sql` is a stray non-classpath file.

### 3.8 Key config (`resources/application.yaml`)
- Seeds via `DataInitializer`: roles list (NGO_ADMIN displayed as "Superuser",
  EXTERNAL_AUDITOR, COMPLIANCE_OFFICER, CHAIRPERSON, TREASURER, SECRETARY, MEMBER), a
  **SYSTEM tenant**, and the **superuser admin** (login `superuser`, phone `+251911000000`,
  password `vsla_slm`, role NGO_ADMIN).
- `sheba.security.jwt.*` (secret, 24h/7d TTLs), **double-barrier** filter (default disabled,
  guards `/scoring/**`), OTP (6 digit / 5 min), reCAPTCHA v2+v3.
- `sheba.phone` (Ethiopia `+251`, prefixes 9/7), `sheba.multitenancy.header: X-Tenant-ID`.
- `sheba.scoring.weights` (savings .50 / loan .40 / attendance .10), thresholds.
- `sheba.integration.core.*` — Core base `http://localhost:8080/api/v1`, endpoints for
  token-share/locations/audit/approvals/health, retries, auto-sync. `fayda.mock-mode: true`.

---

## 4. FLUTTER MOBILE APP (`Sheba-Ledger-Flutter-Mobile-App`) — deep map

**Architecture:** Clean Architecture, offline-first. State: **flutter_bloc** + **GetIt** DI,
plus a **Riverpod `ProviderScope`** wrapper (used for theme/role-simulation providers).
Networking: **Dio + Retrofit** against **two base URLs**. Local DB: **Drift/SQLite**.
Background sync: **workmanager** (15-min periodic) + **connectivity_plus**. Secrets:
**flutter_secure_storage**. Precision money: **decimal** (mirrors Java `BigDecimal`).

### 4.1 lib/ layout
- `main.dart` — DI bootstrap (`getIt` singletons: `AppDatabase`, `ApiClient`, `Connectivity`,
  `SyncManager`, `AuthRepository`, `MeetingRepository`), workmanager `callbackDispatcher`
  (`backgroundSyncTaskKey`), registers periodic sync, wraps app in `ProviderScope` +
  `MultiBlocProvider` (`AuthBloc`, `MeetingWizardBloc`).
- `app.dart` — `ShebaLedgerAppContainer` (MaterialApp) + a `DeviceMockupShellFrame` that
  renders a fake phone bezel and a **developer role-switcher** (M/T/C pills) to preview
  dashboards. Home = `RoleSelectionScreen`.
- `core/`
  - `network/` — `api_client.dart` (two `Dio` instances: identityDio:9000, coreDio:8080,
    null-stripping interceptor), `core_api.dart` + `identity_api.dart` (Retrofit `@RestApi`
    interfaces + DTOs; generated `*.g.dart` are **not present** — need `build_runner`),
    `api_endpoints.dart` **and** `endpoints.dart` (two files, **both** declare
    `class ApiEndpoints` — see §6), interceptors (auth/logging/retry/token_share).
  - `database/` — `app_database.dart` (Drift `@DriftDatabase`), `tables.dart`, DAOs
    (loan/meeting/member/sync_queue).
  - `sync/` — `sync_manager.dart`, `sync_payload_builder.dart`, `background_worker.dart`.
  - `security/` — `secure_storage.dart`, `lockbox_crypto.dart`, `permission_guard.dart`.
  - `calculations/` — `financial_engine.dart`, `decimal_converter.dart`.
  - `theme/design_system.dart`, `errors/error_handler.dart`, `network/network_info.dart`.
- `features/<feature>/{data,domain,presentation}`:
  - `auth/` — data sources + `auth_repository`, `entities`, `permissions`, BLoC
    (`auth_bloc`, `role_context_cubit/state`), screens (`login_screen`, `member_dashboard`,
    `treasurer_dashboard`, `role_selection_screen`).
  - `meeting/` — `meeting_repository`, models, `meeting_wizard_bloc` (the 9-step Secretary
    wizard logic; **no wizard screen UI yet**).
  - `loans/`, `ledger/`, `elections/`, `payments/` (`chapa_repository`),
    `identity/` (`fayda_repository`), `ai_assistant/` (`chatbot_repository`) — **data/repo
    layers only, essentially no screens**.

### 4.2 Drift local schema (`core/database/tables.dart`)
`Users, Groups, Members, Meetings, Attendances, Contributions, Loans, LoanRepayments,
Elections, Ballots, CreditScoreLogs, LockboxApprovals,` and **`SyncQueue`** (autoincrement
queue: trackingUuid, operationType `SAVINGS|LOAN_REPAYMENT|WITHDRAWAL|FINE`, entityPayload
JSON, `syncStatus` 0=PENDING/1=IN_FLIGHT/2=TERMINAL_ERROR/3=RETRY_BACKOFF, processingAttempts,
fallbackRollbackQueries, lastErrorLog). This queue is the heart of offline-first: writes go
local → queue → background worker pushes to Core `/sync/ingest`.

### 4.3 Networking contract (what the app calls)
- `IdentityApi` (→ :9000): `/api/v1/auth/login|register|token/refresh|token/revoke|otp/request`,
  `/api/v1/users/me`, `/api/v1/users/{id}/status`, `/api/v1/tenants`,
  `/api/v1/fayda/request-otp|verify-registration`, `/api/v1/lock-box-approvals(+/{id}/sign)`.
  Key DTOs: `LoginRequest{phoneNumber,password,deviceId}`,
  `AuthResponse{accessToken,refreshToken,tokenVersion,user}`,
  `UserResponse{id,fullName,email,phoneNumber,roles[],status,tokenVersion}`.
- `CoreApi` (→ :8080): `/api/v1/sync/pull|payload|status`, `/api/v1/meetings/start|attendance|
  contributions|loans/process|close`, `/api/v1/reports/summary`, `/api/v1/payments/initialize`,
  `/api/v1/credit-scoring/calculate`, `/api/v1/credit-scoring/history/{userId}`,
  `/api/v1/elections/...`, `/api/v1/fraud/alerts(+/{id}/resolve)`, `/api/v1/profile/image`,
  `/api/v1/loans/{loanId}/documents/agreement`.
- Dev base URLs use `10.0.2.2` (Android emulator → host loopback).

---

## 5. Cross-repo contracts (change one → check the others)

1. **JWT claims** (Identity issues, Core+Flutter consume): `sub=phoneNumber`, `userId`,
   `tenantId`, `role`, **`v`=tokenVersion**. Flutter's `AuthResponse.tokenVersion` and Core's
   introspection mapping both depend on this shape.
2. **Session revocation = tokenVersion** (no blocklist). Logout bumps `User.tokenVersion`.
3. **Role/authority mapping:** Identity's `JwtService.generateAccessToken` publishes the
   user's role in BOTH a singular `role` claim (back-compat) and a plural **`roles`** claim.
   At runtime the Core authorizes via `IdentityOpaqueTokenIntrospector` (the Core SecurityConfig
   does NOT wire `oauth2ResourceServer`, so `CoreJwtAuthenticationConverter` is dormant); the
   introspector reads the plural `roles` claim and prefixes `ROLE_` (uppercased). A
   client-credentials token for `superuser` is mapped to `SUPER_ADMIN` via the `client_id` claim.
   **History:** until 2026-06-26 the login token only carried singular `role`, which the Core
   introspector did not read → real user tokens resolved to `ROLE_AUTHENTICATED` only and every
   role-gated Core endpoint returned 403. Fixed by adding the `roles` claim on the Identity side
   (covered by `JwtServiceTest#generateAccessToken_PublishesRolesClaim` and
   `IdentityOpaqueTokenIntrospectorTest#shouldMapPluralRolesClaimToGrantedAuthorities`).
4. **OAuth client:** `superuser` / `vsla_slm`, client_credentials, scope `api`/`core.api`.
5. **`/locations` payload** (Identity → Core): create/update sends only `{tenantId, status}`;
   Core back-fills region/subcity/woreda/kebele/maxMembers/interestRate/shareValue from the
   Identity **Tenant**. Tenant create/update triggers the push (`CoreServerLocationClient`,
   endpoint configurable via `CORE_LOCATION_ENDPOINT`).
6. **Audit forwarding** (Identity → Core `/core/audit-logs`) and **approvals** push.
7. **Sync/ingest payload** (Flutter `SyncQueue` JSON → Core `/v1/sync/ingest`): operation
   types `SAVINGS|LOAN_REPAYMENT|WITHDRAWAL|FINE`.
8. **Ports / context-paths:** Core 8080 `/api`; Identity 9000 `/api/v1`. Tokens use HS256
   shared secret on Identity; Core validates via introspection (and configured JWKS/fallback).
9. **Member↔User link:** Core `Member.identityUserId` ↔ Identity `User.id`. Core `Location.tenantId`
   / `FraudRule.tenantId` ↔ Identity `Tenant.id`.

---

## 6. Known inconsistencies & gotchas (verify before trusting)

- **Role-name mismatch between servers.** Core uses `SUPER_ADMIN` and `AUDITOR`; Identity
  uses `SUPERUSER` and `EXTERNAL_AUDITOR` (and seeds the admin with role **`NGO_ADMIN`** but
  display "Superuser"). Cross-service `@PreAuthorize` strings differ — when wiring a new
  cross-cutting endpoint, confirm which role string the *validating* server expects. The
  mobile-relevant roles line up though: Identity `SECRETARY/TREASURER/MEMBER/CHAIRPERSON/NGO_ADMIN`
  → Core `ROLE_SECRETARY/TREASURER/MEMBER/CHAIRPERSON/NGO_ADMIN` (see contract §5.3). Note
  Identity `EXTERNAL_AUDITOR` does NOT map to Core's `AUDITOR`, and Identity `SUPERUSER` →
  `ROLE_SUPERUSER` (not Core's `SUPER_ADMIN`) — but the seeded superuser actually has role
  `NGO_ADMIN` + the `superuser` subject, and Core grants it `SUPER_ADMIN` via the subject/client_id
  checks, so admin access still works.
- **[RESOLVED 2026-06-26] Login tokens now authorize against the Core.** Previously the
  Identity login JWT carried role only in a singular `role` claim the Core never read, so
  member/secretary/treasurer tokens got `ROLE_AUTHENTICATED` only (403 on `/v1/meetings/*`,
  `/v1/sync/ingest`, treasurer actions, etc.). Fixed by emitting a plural `roles` claim from
  `JwtService` (§5.3). Mobile Core-backed, role-gated features are now reachable with a normal
  user login token.
- **Flutter has two `ApiEndpoints` classes** (`api_endpoints.dart` and `endpoints.dart`) with
  **overlapping but divergent** path constants (e.g. `/sync/manual` vs `/sync/manual-trigger`,
  `/sync/payload` vs `/sync/ingest`). `api_client.dart` imports `endpoints.dart`. Treat
  `api_endpoints.dart` as partly stale.
- **Some `CoreApi` routes target the wrong server.** `CoreApi` (coreDio:8080) declares
  `/api/v1/elections/...` and `/api/v1/credit-scoring/...`, but **elections and credit
  scoring live on the Identity Server**. Those calls will 404 against Core as written.
- **Flutter app does not currently compile as-is.** `main.dart`/`app.dart` import
  `package:flutter_riverpod/...` but **`flutter_riverpod` is not in `pubspec.yaml`**; `app.dart`
  imports `features/ledger/presentation/screens/{member,treasurer,chairperson}_dashboard.dart`
  but those screen files live under `features/auth/presentation/screens/` (and
  **`chairperson_dashboard.dart` does not exist anywhere**); `app.dart` also uses
  non-existent APIs (`Container(maxHeight/maxWidth:)`, `Colors.allGray`, `Colors.emerald`).
  Retrofit/Drift/json `*.g.dart` generated files are absent (need `dart run build_runner build`).
  **Net:** the mobile repo is a ~20–30% prototype — solid foundation (DI, Drift, Dio, sync
  engine, repositories) but most screens are stubs/mock data and there is effectively **0 test
  coverage** (only the default `widget_test.dart`).
- **Secrets are checked in** (dev convenience): JWT secret, Africa's Talking sandbox key,
  `superuser/vsla_slm`. Must be overridden by env in prod (`application-prod.yml` tightens
  CORS/SSL/swagger but not these).
- **Duplicate Flyway versions** on Identity (two V19, two V20) and a stray
  `src/main/entity/V2__users.sql` outside the migration classpath.
- **Role write-protection commented out** on `RoleController` POST/PUT (`@PreAuthorize` lines
  are `//`-disabled).
- **`flutter/` in the backend root is the Flutter SDK**, not app code.

---

## 7. How to run / build (quick reference)

- **Core Server:** `mvn spring-boot:run` (boots `local` → H2, no Redis/AI/Flyway needed).
  Swagger: `http://localhost:8080/api/v1/swagger-ui.html`. Java 25 required
  (`setup-env.sh` sets `JAVA_HOME`). Full stack: `docker compose up`.
- **Identity Server:** `./gradlew bootRun` (needs Postgres `sheba_identity`/`sheba_auth`).
  Swagger: `http://localhost:9000/api/v1/swagger-ui.html`. Seeds superuser on first boot.
- **Flutter app:** `flutter pub get` → `dart run build_runner build --delete-conflicting-outputs`
  → `flutter run`. *(Will not build until the §6 issues — missing `flutter_riverpod` dep,
  missing screen files, `app.dart` API errors — are fixed.)*

## 8. Source-of-truth docs in the repo
- `Sheba-Leger-Backend/README.md` — Core Server narrative + endpoint tables (slightly behind
  code: says Boot 4.0.4 / Java 21-or-25; pom is 4.0.6 / Java 25).
- `Sheba-Leger-Backend/src/main/resources/docs/` — the **SRS**, **SDS**, **Project Proposal**,
  and **Shebabot RAG Knowledge Base** PDFs (authoritative product/requirements documents).
- `Sheba-Leger-Backend/migration-progress.md` — recent CWE-434 upload-hardening focus.
- `Sheba-Ledger-Flutter-Mobile-App/Mobile_Flutter.md` — large prior mobile design doc.
- `Sheba-Ledger-Microfinance-App/README.md`, `test-token-sharing.ps1` — identity run/test notes.

---
*If you (an AI) just read this file, you have the equivalent structural understanding of the
three repos. Open the named file only when you need exact line-level logic; re-confirm
anything in §6 against current source, since this is an actively developed capstone project.*
