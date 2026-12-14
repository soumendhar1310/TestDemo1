# TASK-4 handoff: products, applications, eligibility and details (FR-001, FR-002)

Backend base package `com.onboarding.account`; BFF in `/repos/testdemo1/bff`. `./mvnw -B -ntp verify` runs 125 tests, the BFF `npx vitest run` runs 67.

## Endpoints as mounted (prefix `/api/v1`)
Every list returns `{items, page, pageSize, totalCount}` (page is zero-based). `?ids=a,b,c` is a batch lookup (at most 100, policy
`api.batch_ids.max`; unknown ids are omitted, not 404; no paging). Errors are `application/problem+json` with `code`, `correlationId`, `errors[]`.

| Method and path | Auth | Request | Response |
|---|---|---|---|
| `GET /api/v1/products?productType=&ids=&page=&size=` | public | | page of `ProductResponse{id, productCode, productType, displayName, summaryText, rateDescription, rateBasisPoints, accessTermsText, isActive, effectiveFrom, effectiveTo}` |
| `GET /api/v1/products/{productId}` | public | | `ProductResponse`; 404 `NOT_FOUND` |
| `GET /api/v1/products/{productId}/eligibility-requirements` | applicant | | `{productId, rulesetVersionLabel, questions[{questionCode,prompt,answerType,choices,required}], declarations[{declarationType,declarationVersion,text}], sourceOfFundsCategories[], supportNeedCategories[]}`; 503 `DEPENDENCY_UNAVAILABLE` when the engine does not answer within policy `adapter.timeout.rules_engine.ms` |
| `POST /api/v1/applications` | public with `registration`, or applicant bearer | header `Idempotency-Key` (8-100 chars, required); `{productId, registration?{givenName,familyName,email,password(12-128)}}` | `StartApplicationResponse{application, restored, resumptionToken, resumptionTokenExpiresAt, session?{token,tokenType,expiresAt,principal}}`. 201 + `Location` when created; 200 when restored or replayed (replay adds `Idempotency-Replayed: true`). 409 `DUPLICATE_APPLICANT`, 409 `IDEMPOTENCY_KEY_REUSED`, 401 with no registration and no token, 404 unknown product |
| `POST /api/v1/applications/resume` | public | `{resumptionToken}` | `StartApplicationResponse` (200, `restored:true`, new `session`, rotated token). 401 `RESUMPTION_TOKEN_INVALID` for unknown or expired; rate limited by client address (429) |
| `GET /api/v1/applications?lifecycleState=&ids=&page=&size=` | applicant (own); analyst only with `ids` (else 403) | | page of `ApplicationResponse{id, applicationReference, applicantId, productId, lifecycleState, startedAt, submittedAt, lastResumedAt, terminalAt, lastMeaningfulStage, version}` |
| `GET /api/v1/applications/{applicationId}` | owner or analyst | | `ApplicationResponse`; 403 other applicant, 404 unknown |
| `GET /api/v1/applications/{applicationId}/details` | owner or analyst | | `{applicationId, personalDetails?, addresses[], income?, declarations[], eligibility?, supportNeeds[]}` (sections not yet captured are null or empty) |
| `PUT /api/v1/applications/{applicationId}/details` | owner | header `Idempotency-Key`; `{applicationVersion?, eligibilityAnswers[{questionCode,answer}], personalDetails, addresses[], income, declarations[{declarationType,declarationVersion,isAffirmed}]}` | `{application, eligibility{isEligible, basicAccountEligible, outcomeReasonCode, rulesetVersionLabel, assessedAt}}`. 400 `VALIDATION_FAILED` with `errors[{field,code,message}]`; 409 `OPTIMISTIC_LOCK_CONFLICT` (stale `applicationVersion`), 409 `INVALID_STATE_TRANSITION`; 503 engine timeout (nothing changes) |
| `POST /api/v1/applications/{applicationId}/support-needs` | owner | `{supportNeedCategory, supportNeedNote?, consented}` | `VulnerabilityMarkerResponse`; 201 created, 200 repeat of a category (note replaced); 400 when `consented` is not true |

Validation (all in `errors[]`, field paths like `addresses[0].postcode`, `declarations.UK_TAX_RESIDENT`, `eligibilityAnswers.UK_RESIDENT_18_PLUS`):
required eligibility answers, date of birth in the past, exactly one current address, 2-letter country code, full UK postcode for GB,
no future move-in date, previous address needed when the current one is under 3 years old, no overlapping periods, 3-letter currency, known
source-of-funds category, every required declaration affirmed.

## Flows
- **Start** (Algorithm A, one transaction): idempotency check -> active product -> optional registration (creates applicant + bcrypt credential + session; email already used = `DUPLICATE_APPLICANT`) ->
  existing non-terminal application for applicant and product is restored, else a `STARTED` application with `ApplicationStarted` and an `EVENT_PUBLISH` work item. Every start/restore/resume issues a new resumption token
  (only its SHA-256 hash is stored in `application.resumption_token_hash`; expiry from policy `application.resumption.token_ttl.hours`). A `uq_application_active` race is retried once and returns the winner's row as a restore.
- **saveDetails**: ownership, idempotency, state in {STARTED, DETAILS_CAPTURED}, version check, validation, synchronous `RulesEnginePort.assess` (bounded by policy timeout), then in one transaction: applicant details, address history, income, declarations and a new
  `eligibility_assessment` (previous row's `current_marker` cleared) are stored and STARTED moves to DETAILS_CAPTURED through `LifecycleStateMachine`. Not-UK-resident gives `isEligible:false` (reason `NOT_UK_RESIDENT_18_PLUS`) and does NOT decline. The application `version` changes only when the application row changes (first save), so send back the `version` from the last read.
- **recordSupportNeed**: consent required, one marker per category, never changes the state, never a decline reason.
- `LifecycleStateMachine` is the only place states change (API spec section 6 plus ABANDONED from any non-terminal state); anything else is 409 `INVALID_STATE_TRANSITION`.
  Later tasks call `stateMachine.transition(application, target, actor)` (it sets `terminal_at` and clears `active_marker` for terminal states).

## Shared pieces added (reuse, do not copy)
`ApplicationAccess.readable/owned` (ownership and analyst checks), `PagingService` (page size and batch ids from policy), `RulesEnginePort` + `SandboxRulesEngineAdapter` + `RulesEngineClient` (timeout wrapper),
`AuthService.openSession(credential, clientAddress)` (session for an already verified credential), `@OptionalUser CurrentUser` (public operations), `DependencyUnavailableException` (503), `PolicyService` constants `API_PAGE_MAX_SIZE`, `API_BATCH_IDS_MAX`, `RESUMPTION_TOKEN_TTL_HOURS`, `RULES_ENGINE_TIMEOUT_MS`.
`ApplicationService.startFor(applicantId, productId, reference)` is the seed entry point. Public routes in `SecurityConfig`: GET products, POST applications and resume. `GlobalExceptionHandler` now also maps `HandlerMethodValidationException` and SQLite constraint errors (`JpaSystemException`) to 400 / 409.
`application.yml` sets Hikari `transaction_mode=IMMEDIATE` (SQLite only, env `SQLITE_TRANSACTION_MODE`) so a read-then-write transaction cannot fail with `SQLITE_BUSY_SNAPSHOT` when the work item runner commits in between.
Test support: `support/ApiSupport` (JSON calls with bearer and Idempotency-Key, `register(http, productId)`, `validDetails()`).

## Seed (idempotent; development, local, test)
- Ruleset `ELIG-2025.1` ELIGIBILITY, active.
- Products (code, type): `EVERYDAY_CURRENT` (CURRENT, "0.50% AER (variable)", 50 bp, "Instantly, by debit card, online and mobile banking and cash machines", no monthly fee), `EASY_ACCESS_SAVER` (SAVINGS, "4.10% AER (variable)", 410 bp, "Withdraw online at any time to your nominated bank account"), `BASIC_BANK_ACCOUNT` (BASIC_BANK, no rate).
- Saver terms `v3.2` CURRENT (in force 2025-11-01) linked to three required CONSUMER_DUTY disclosures (who it is for, what it costs, what support we give) and the PRODUCT_INFORMATION key facts.
- Logins (password `Demo-Passw0rd!`, from `backend/dev.env`):
  - `amara.okafor@demo.local`: STARTED, Everyday Current Account, reference `APP-48213` (wireframe 1 resume card).
  - `ben.carter@demo.local`: STARTED, Easy Access Saver, `APP-48214` (wireframe 2: go to details).
  - `chloe.evans@demo.local`: DETAILS_CAPTURED, Easy Access Saver, `APP-48215`: address (12 Mill Lane, Leeds, LS1 4AP), income 32,000 GBP salary, three affirmed declarations, eligible assessment, consented markers LARGE_PRINT and EXTRA_DECISION_TIME (already captured).
  - The other personas have no application yet (TASK-6 / TASK-8 attach theirs).
- Sandbox engine questions: `UK_RESIDENT_18_PLUS`, `EXISTING_CUSTOMER` (answers `true`/`false`); declarations `OWN_BEHALF`, `UK_TAX_RESIDENT`, `INFORMATION_ACCURATE` (version `1.0`); source of funds `SALARY, SAVINGS, PENSION, GIFT_OR_INHERITANCE`.

## BFF (`/graphql`)
Schemas `products.graphql`, `applications.graphql`; resolvers `products.resolvers.ts`, `applications.resolvers.ts`; data sources `ProductsApi`, `ApplicationsApi`; loaders `productsById`, `applicationsById` in `loaders/batch.ts` (chunks of 100, key order, `null` for missing, primed by list queries).
- Queries: `products(type,page,size)`, `product(id)` (null on 404), `application(id)` (null when missing), `myApplications(lifecycleState,page,size)`, `applicationDetails(applicationId)`, `eligibilityRequirements(productId)` (nullable: a 503 nulls only this field and reports `INTERNAL_SERVER_ERROR` with the correlation id). `Application.product` resolves through `productsById`.
- Mutations: `startApplication`, `resumeApplication`, `saveDetails`, `recordSupportNeed`; `idempotencyKey` in the input is sent as the `Idempotency-Key` header (never in the body). Writes are never retried. Backend 400 -> `BAD_USER_INPUT` with `fieldErrors`, 409 -> `CONFLICT` (+ `backendCode`).
- Dates of birth and move-in dates are `YYYY-MM-DD` strings; `annualIncomeMinor` is a `Float` (whole minor units).
- `backend/openapi.json` operationIds now follow the API spec (`listProducts`, `startApplication`, `saveDetails`, ...); `bff/src/__generated__` regenerated.

## Notes
- SQLite has no CHECK constraints from the changelog (Liquibase on SQLite does not emit them), so consent, marker and current-marker rules are enforced by services and unique indexes.
- The shared `SeedIdempotencyTest` no longer asserts exact applicant and credential totals (feature tests register extra applicants in the shared database); it asserts counts do not change on a re-run.
