# TASK-6 handoff: identity and screening (FR-003, FR-004)

Backend base package `com.onboarding.account`; BFF in `/repos/testdemo1/bff`. `./mvnw -B -ntp verify` runs 171 tests, BFF `npx vitest run` runs 82.

## Endpoints as mounted (prefix `/api/v1`)
| Method and path | Auth | Request | Response |
|---|---|---|---|
| `PUT /auth/passcode` | applicant | `{passcode}` 6..12 digits | 204; 400 `VALIDATION_FAILED`. Stores a bcrypt hash only |
| `POST /auth/passcode/verify` | applicant | `{passcode}` | 204; 401 `INVALID_CREDENTIALS`; 429 `RATE_LIMITED`. Attempts go to `login_attempt` (login name `passcode:<login>`) and `audit_log`; same limits as login |
| `PUT /applicants/{applicantId}/biometric-enrolment` | applicant (own id) | `{enrolmentStatus NOT_ENROLLED/ENROLLED/REVOKED, secureStoreReference?}` | 200 `BiometricEnrollmentReferenceResponse`; 403 for another applicant. ENROLLED needs a reference. One row per applicant, a repeat replaces it |
| `POST /applications/{id}/identity-checks` | owner | header `Idempotency-Key` | **202 `WorkItemReceipt{workItemId, workType, workStatus, applicationId, applicationState, correlationId, acceptedAt}`**; replay adds `Idempotency-Replayed: true`; 409 `INVALID_STATE_TRANSITION` (not DETAILS_CAPTURED/IDENTITY_PENDING, or an outcome already exists) |
| `GET /applications/{id}/identity` | owner or analyst | | `IdentityStatusResponse{applicationId, applicationState, verification?{id,applicationId,verificationResult,verifiedAt?,method,providerReference?,failureClassification?}, documents[], biometric?}`; absent fields are omitted from the JSON |
| `POST /applications/{id}/identity-documents` | owner | header `Idempotency-Key`; `{documentType PASSPORT/DRIVING_LICENCE, expiryDate, captureReference?}` | 202 `FallbackDocumentResponse{document, workItem: WorkItemReceipt}`; 400 `DOCUMENT_EXPIRED` (expiry not in the future); 400 for a type outside policy `identity.fallback.document_types`; 409 when not IDENTITY_PENDING with a PENDING/UNAVAILABLE verification |
| `GET /applications/{id}/status` | owner or analyst | | `ApplicationStatusResponse{applicationId, applicationReference, lifecycleState, statusLabel, identityProgress, checksProgress, referralOpen, replyBy?, checksDelayed, lastUpdatedAt}` |
| `GET /applications/{id}/screening` | analyst only (applicant 403) | | `ScreeningEvidenceResponse{applicationId, results[{id,screeningType,matchOutcome,resultStatus,providerReference,screenedAt}], risk?{id,riskRating,riskScore,requiresEdd,assessedAt}, screeningCompletedAt?}` |

Progress values: `NOT_STARTED, IN_PROGRESS, COMPLETED, NEEDS_REVIEW`. The status read never matches on screening type or rating: a hit shows as `checksProgress=NEEDS_REVIEW` through the open referral only. `replyBy` = earliest open case target. `checksDelayed` = an IDENTITY_CHECK (while IDENTITY_PENDING) or SCREENING_RUN (while SCREENING) work item is RETRY_WAIT or FAILED. There is no endpoint that starts or changes screening.
Spec note: the status DTO follows the task (`lastUpdatedAt`, `replyBy`, `checksDelayed`), not the older `updatedAt`/`decisionTargetAt` names in the API specification.

## Sandbox behaviour (applicant email prefix, adapters `app.adapters.mode=sandbox`)
- `idfail.` identity FAILED. `unavail.` digital identity UNAVAILABLE (the DOCUMENT route still works) and screening UNAVAILABLE for every type. `pep.` PEP MATCH, score 45 (MEDIUM). `highrisk.` all CLEAR, score 85 (HIGH). Otherwise PASSED, CLEAR, score 10 (LOW).
- A document-route result is FAILED when the document is expired (`DOCUMENT_EXPIRED`) or the email has the `idfail.` prefix. Risk thresholds come from policy `risk.rating.thresholds` (dev: `medium>=40;high>=70`).

## Flows
- `startIdentityCheck`: one transaction: state IDENTITY_PENDING, a PENDING `identity_verification` (method DIGITAL), one `IDENTITY_CHECK` work item. The provider is never called inline. An UNAVAILABLE verification is retired and replaced on retry.
- `IdentityCheckHandler` (provider call outside any transaction): PASSED -> `IdentityVerified` event, SCREENING, `SCREENING_RUN` work item. FAILED -> `IdentityFailed`, `ReferralService.raise(FAILED_IDENTITY)` (target from `referral.decision_target.hours`; when unset the whole outcome rolls back, state stays IDENTITY_PENDING and the item retries), `CASE_SYNC` item, MANUAL_REVIEW. UNAVAILABLE: recorded, state unchanged, item retries.
- `ScreeningRunHandler`: run reference `run-<workItemId>` (retry and re-run safe). One `screening_result` per type, then `risk_assessment` and `ScreeningCompleted`. PEP match or potential match, a HIGH rating, or any sanctions result that is not CLEAR -> referral (`PEP` / `HIGH_RISK`) + MANUAL_REVIEW. CLEAR and not HIGH -> state machine to APPROVED automatically. Any UNAVAILABLE result is stored (status FAILED), never a pass, state stays SCREENING, the item retries.
- `ReferralService.raise(applicationId, trigger, reason)`: case reference `RC-nnnn` (next above the highest in use; seeds are RC-1042..RC-1060), `open_marker=OPEN`, returns the open case for the same trigger instead of a duplicate, queues `CASE_SYNC`, records `ReferralRaised`. `CaseSyncHandler` calls `CaseManagementPort` (sandbox adapter) and stores `case_management_reference`.
- Ports: `IdentityProviderPort`, `ScreeningPort`, `CaseManagementPort`, each with a `Sandbox*Adapter`.

## Seed personas (idempotent, password `Demo-Passw0rd!`, `@demo.local`)
| Persona | State | Notes |
|---|---|---|
| `dev.patel` (APP-48216) | SCREENING | identity PASSED, no work item, stays in progress |
| `unavail.erin.walsh` (APP-48217) | SCREENING | `SCREENING_RUN` item; sandbox UNAVAILABLE keeps it RETRY_WAIT, so `checksDelayed=true` once the runner has tried it |
| `elena.rossi` (APP-48218) | MANUAL_REVIEW | identity FAILED (expired passport, REJECTED), MEDIUM risk, sanctions/PEP clear, case RC-1051 FAILED_IDENTITY target now+4d assigned to `analyst@demo.local`, consented LARGE_PRINT + EXTRA_DECISION_TIME |
| `farid.khan` (APP-48219) | MANUAL_REVIEW | RC-1042 PEP, now+2d, assigned to `r.patel@demo.local` |
| `grace.liu` (APP-48220) | MANUAL_REVIEW | RC-1057 HIGH_RISK, now+5d, unassigned |
| `henry.adeyemi` (APP-48221) | MANUAL_REVIEW | RC-1060 VULNERABILITY_REVIEW, now+6d, unassigned, reason "Consented vulnerability, decline considered" (event causation), consented EXTRA_DECISION_TIME |

Seeded cases already carry a case-management reference and queue no `CASE_SYNC`. Code: `IdentityScreeningSeedService` + `seed/IdentityScreeningSeeder` (order 60).

## BFF
`schema/identity.graphql`, `schema/status.graphql`, `datasources/identity-api.ts` (`IdentityApi`, in context as `dataSources.identity`), `resolvers/identity.resolvers.ts`, `resolvers/status.resolvers.ts`.
Queries `identityStatus(applicationId)`, `applicationStatus(applicationId)`. Mutations `setPasscode`, `verifyPasscode`, `enrolBiometric`, `startIdentityCheck` (payload `receipt`), `submitFallbackDocument` (payload `document` + `receipt`). `idempotencyKey` in the input is sent as the header. A wrong passcode maps to `UNAUTHENTICATED` (+`backendCode INVALID_CREDENTIALS`); `DOCUMENT_EXPIRED` maps to `BAD_USER_INPUT`. No screening mutation or rule in the BFF.

## Notes for later tasks
- SQLite stores UUIDs as 16-byte blobs: raw SQL in tests binds bytes (`IdentityFlow.id(uuid)`, `TestData.bytes`). `support/IdentityFlow` drives register -> details -> start check -> runner.
- `ReferralService.recordAssignment` is only the seed's assignment writer; FR-005's assign endpoint (analyst checks, unassigning) is still to be built on `ReferralCaseAssignmentRepository`.
- `CatalogueSeedTest` (TASK-4) now checks `iris.novak` for "no application yet", because `dev.patel` has one.
