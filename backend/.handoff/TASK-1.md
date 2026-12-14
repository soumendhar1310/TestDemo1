# TASK-1 handoff: backend scaffold, auth, shared components

Base package `com.onboarding.account`. Run from `/app/data/projects/ea8d623d1604/output/89eccf06ffe3/repos/testdemo1/backend` with `./mvnw -B -ntp verify` (68 tests).

## Endpoints as mounted (prefix `/api/v1` applied once in `config/WebConfig`; controllers declare only `/auth`)
- `POST /api/v1/auth/login` - request `{loginName, password}` -> `200 LoginResponse{token, tokenType:"Bearer", expiresAt, principal}`.
  `principal = {userId, loginName, principalType (APPLICANT|ANALYST), displayName, applicantId, analystId, roles[]}`.
  401 `UNAUTHENTICATED` (generic message), 429 `RATE_LIMITED`, 400 `VALIDATION_FAILED` with `errors[]`.
- `POST /api/v1/auth/logout` - 204; the session row is revoked, the same token then gets 401 at once.
- `GET /api/v1/auth/me` - `PrincipalResponse` (same shape as `principal`).
- Open without a token: login, `/actuator/health/**`, `/actuator/info`, `/actuator/prometheus`, and (when `DOCS_ENABLED`) `/v3/api-docs`, `/swagger-ui*`.
- Errors: `application/problem+json` `{type,title,status,detail,code,correlationId,errors[],failingGates[]}`; header `X-Correlation-ID` echoed.

## Seed logins (all from `backend/dev.env`)
- Applicant password `APP_SEED_PASSWORD` = `Demo-Passw0rd!` for: `amara.okafor` (APP_SEED_EMAIL), `ben.carter`, `chloe.evans`, `dev.patel`,
  `unavail.erin.walsh`, `elena.rossi`, `farid.khan`, `grace.liu`, `henry.adeyemi`, `iris.novak`, `jonas.weber`, `kira.tan` (all `@demo.local`).
- Analysts password `APP_SEED_ANALYST_PASSWORD` = `Analyst-Passw0rd!`: `analyst@demo.local` (display "Onboarding Analyst"), `r.patel@demo.local` (display "R. Patel"); both hold role `ONBOARDING_ANALYST`.
- Applicant rows have only given/family name + email. NO applications are seeded: later tasks attach them (by applicant email) in `seed/`
  with `@SeedEnabled` + `@Order(>40)`. Seeders are idempotent; look people up through `ApplicantService.findIdByEmail` / `AnalystService.findIdByStaffReference`
  (staff refs `staff-analyst-001`, `staff-analyst-002`).
- Roles: `ONBOARDING_ANALYST` (constant `OnboardingRole.ONBOARDING_ANALYST`), applicants get synthetic role `APPLICANT`. Authorities are `ROLE_<name>`.

## What later tasks reuse (never re-implement)
- `security.CurrentUser(userId, sessionId, loginName, principalType, principalId, roles)`; declare it as a controller parameter (`@Parameter(hidden = true)` for OpenAPI). `principalId` is the applicant or analyst id.
- `service.PolicyService` (`getInt/getBoolean/getText`, `findInt`; PENDING_APPROVAL or null -> `PolicyNotConfiguredException` -> 503 `POLICY_NOT_CONFIGURED`). `PolicyDevSeeder` writes ASSUMPTION values (e.g. `referral.decision_target.hours=72`); add keys to its map when a later task needs one.
- `service.IdempotencyService.begin(op, principal, key, requestHash, applicationId)` -> `IdempotencyOutcome(replay,...)`, then `complete(...)`; same transaction as the write.
- `service.ApplicationEventService.record(RecordEventCommand)`: saves the event, enqueues the `EVENT_PUBLISH` work item, publishes `ApplicationEventRecorded` after commit through `event.AfterCommitPublisher`. Validates the AgentOutput rules (ck_ae_agent_fields) as `ValidationException`.
- `service.WorkItemService.enqueue(EnqueueWorkCommand)` (idempotent on type+key); `service.WorkItemRunner` polls (`app.work-items.poll-interval-ms`) and is woken by recorded events; add a handler by implementing `WorkItemHandler` (`workType()`, `handle(WorkClaim)`) as a `@Component`; throw to retry with exponential backoff, attempts capped by policy `work_item.max_attempts`. `runDueNow()` is public for tests.
- `service.AuditService.record(...)`; `AuditService.loginSucceeded/...`. No personal data in `detail_redacted` (use `util.Masking`).
- `adapter.EventStreamingPort` + `SandboxEventStreamingAdapter` (`published()` lists accepted events; active when `app.adapters.mode=sandbox`, the default). Other ports are added by their owning tasks following the same pattern.
- Exceptions (`exception/`): `NotFoundException`, `ConflictException`, `UnauthenticatedException`, `ForbiddenException`, `RateLimitedException`, `ValidationException(message, List<FieldViolation>)`, `GateFailedException(code, message, failingGates)`, `PolicyNotConfiguredException`, base `ApiException(status, code, message)`. Services throw these; `web.GlobalExceptionHandler` maps them (and `DataIntegrityViolationException` -> 409).
- `dto.common.PageResponse{items,page,pageSize,totalCount}`; DTOs are records; `mapper/` holds static mappers.
- Base classes: `model.BaseEntity` (UUID id from Java, `@Version`, `createdAt`/`updatedAt` by auditing) and `model.TimestampedEntity` (for natural keys). `Clock` bean truncates to milliseconds - inject it, never `Instant.now()`.
- `work_item.application_id` and `application_event.application_id` are plain UUID columns; the `application` table exists (changeset 0003) and `TestData.insertApplication(jdbc, applicantId)` inserts one via JDBC until TASK-4 adds the entity.
- Transactions: never `REQUIRES_NEW`. `AuthService`/`SessionService.authenticate` are deliberately not one transaction (SQLite single writer, failure rows must commit).

## Test support (src/test/java/com/onboarding/account/support)
- `@IntegrationTest` (one shared Spring config: random port, profile `test`, fresh SQLite `target/test-app.db` from Liquibase, seed on). Do not add per-class `@MockBean`/`@TestPropertySource`.
- `AuthTestSupport.login(TestRestTemplate, persona)` -> bearer token via the real login endpoint; personas `applicant()`, `applicant("ben.carter")`, `analyst()`, `analyst("r.patel")` read `dev.env`. It sends a fresh `X-Forwarded-For` per login so the login rate limiter (state in `login_attempt`) never couples tests.
- `TestData` entity factories (`applicant()`, `analyst()`, `applicantCredential(..)`, `policy(..)`), `insertApplication(..)`.
- `ArchitectureTest` enforces layering, DTOs are records, no entity in controller signatures, no `REQUIRES_NEW`, no field `@Autowired`.
- `OpenApiExportTest` rewrites `backend/openapi.json`; commit it after adding endpoints.

## Deviations / notes
- Changelog copied from the design with ONE change: `bigint` + `autoIncrement` ids (login_attempt, application_event, audit_log, customer_notification) use property `${autoinc.type}` (master: `bigint` on PostgreSQL, `integer` on SQLite) because SQLite rejects `BIGINT ... AUTOINCREMENT`. Columns remain 64-bit on SQLite (INTEGER) and PostgreSQL (bigint).
- JWT via jjwt 0.12.6 (HS256, `exp`, `iss`, session id as `jti`); only the SHA-256 token hash is stored. Session inactivity is enforced once policy `auth.session.inactivity_timeout.minutes` is approved/assumed (dev seed: 30).
- Login limit: 5 failures per 900 s per login name OR per client address (dev seed values; `X-Forwarded-For` first entry, set by the BFF).
- Erasure: `ApplicantService.erase(id)` anonymises the applicant, disables the credential and revokes sessions. Retention periods are unresolved in the sources and not invented.
