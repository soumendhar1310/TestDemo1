# TASK-8 handoff: FR-005 decision and status, FR-006 terms, funding and opening

Base path for every endpoint: `/api/v1` (mounted once by `WebConfig`). Lists are `{items,page,pageSize,totalCount}`.
Errors are `application/problem+json` with `code`, `correlationId`, `errors[]` and `failingGates[]`.

## Endpoints

| Method and path | Role | Success | Notes |
|---|---|---|---|
| `GET /referrals?status&trigger&assignedToMe&ids&page&size` | analyst | 200 `ReferralCase` page | ordered by `decisionTargetAt` then reference; open cases only unless `status` or `ids` is given |
| `GET /referrals/{caseId}` | analyst | 200 detail | `case`, `application`, `identity`, `screening`, `eligibility`, `assignments`, `supportNeeds`, `vulnerabilityReviews`, `decisions`, `caseManagementReference` |
| `POST /referrals/{caseId}/assignments` | analyst | 201 detail | body `{analystId, assignmentReason?, caseVersion}`; closes the active assignment, opens the next |
| `POST /referrals/{caseId}/vulnerability-reviews` | analyst | 201 review | reviewer is the signed-in analyst |
| `POST /referrals/{caseId}/decisions` | analyst | 201 (200 replay) `{decision, application, case}` | body `{outcome, caseVersion, declineReasons?, vulnerabilityReviewId?, decisionEvidence?}`; `Idempotency-Key` optional |
| `GET /decisions?applicationId \| ids` | applicant (own), analyst | 200 page | applicant view omits `analystId`, `decisionSource`, `vulnerabilityReviewId` |
| `GET /decisions/{decisionId}` | applicant (own), analyst | 200 | |
| `POST /applications/{id}/agent-runs` | analyst (triage, summary), owner (help) | 201 | `advisoryOnly` always true; 503 and a FAILED run when the agent throws |
| `GET /products/{productId}/current-terms` | applicant | 200 | single CURRENT version, ordered disclosures |
| `POST /applications/{id}/consents` | owner | 201 (200 replay) | `Idempotency-Key` required |
| `POST /applications/{id}/payees` | owner | 201 `{payee, linked}` | 503 when the gateway does not answer; `Idempotency-Key` required |
| `GET /applications/{id}/payees?ids` | owner, analyst | 200 page | |
| `POST /applications/{id}/funding` | owner | 201 | 409 `PAYEE_NOT_LINKED` without a link |
| `GET /applications/{id}/opening-readiness` | owner, analyst | 200 | six gates in policy order and `openingAllowed` |
| `POST /applications/{id}/account-opening` | owner | 202 `WorkItemReceipt` | body `{applicationVersion}`; 409 `GATE_NOT_PASSED` with `failingGates` creates nothing |
| `GET /applications/{id}/account`, `GET /accounts/{accountId}` | owner, analyst | 200 | identifiers masked; `coreBankingReference` analysts only; 404 until opened |

Shapes to know: `ReferralCase` = `{id, caseReference, applicationId, trigger, caseStatus, decisionTargetAt, currentAnalystId, consentedVulnerabilityMarker, createdAt, version}`. `GateProblem` = the problem body plus `failingGates: ["IDENTITY_PASSED", ...]`. The detail and decide responses use the JSON key `case`.

## Rules implemented

- `DecisionService.decide` (Algorithm C): analyst role, then `caseVersion` (409 `OPTIMISTIC_LOCK_CONFLICT`). APPROVED needs identity PASSED and sanctions CLEAR (409 `GATE_NOT_PASSED`). REFERRED keeps MANUAL_REVIEW and the case open. DECLINED needs non-blank reasons of at most 500 characters without `<` or `>` (400), a recorded review when a consented marker exists (409 `VULNERABILITY_REVIEW_REQUIRED`), creates a `basic_account_offer` for a CURRENT or SAVINGS product with `basicAccountEligible`, and moves the application to DECLINED. Decision, reasons, offer, state, `ReferralDecided`, `DecisionIssued` and a `customer_notification` row commit together; the open marker is cleared; `decisionSource` is always ANALYST.
- `GateEvaluator` evaluates the gates named in policy `opening.required_gates`, in that order. A missing record is never a pass. `LifecycleGateService` wraps it for opening, approval and decline.
- `OpeningService.requestOpening` (Algorithm B): application must be APPROVED and `applicationVersion` must match; failing gates give 409 and create no work item, account or identifier. Otherwise one `ACCOUNT_OPEN` item, keyed by application and the client key, so a repeated key returns the same receipt.
- `AccountOpenHandler` calls `CoreBankingPort` with the key and writes account, identifiers, `ACCOUNT_OPENED` and `AccountOpened` only on authoritative success. Any failure throws, so the item retries and the application stays APPROVED.
- `PayeeService.submitPayee`: payee stored masked (`****` plus last four, SHA-256 of the value), CoP called within `adapter.timeout.cop.ms` outside any transaction, result recorded before the link, link only for RECORDED and MATCH. An outage records UNAVAILABLE, releases the idempotency key and answers 503.
- Agents: `AgentService`, `ScreeningTriageAgent`, `ReferralSummaryAgent`, `CustomerHelpAgent`. They write `agent_run` and an `AgentOutput` event. ArchUnit forbids any dependency on `DecisionService`, `LifecycleStateMachine` and `OpeningService`.
- Sandbox CoP: exact name MATCH, one differing token CLOSE_MATCH, otherwise NO_MATCH; an account value ending `0000` simulates an outage. Sandbox core banking: sort code `00-00-00`, 8-digit number derived from the key.

## Seed logins (password from `backend/dev.env`, same as every other persona)

| Login | Screen | State |
|---|---|---|
| `analyst@demo.local` | analyst queue | RC-1042 (PEP), RC-1051 (failed identity), RC-1057 (high risk), RC-1060 (vulnerability review) open |
| `iris.novak` | applicant decision view | DECLINED by an analyst; reasons "We could not match the address you gave with the records we hold for you." and "We were not able to confirm the source of the money you plan to pay in."; basic account offer to Basic Bank Account (case RC-1030 is DECIDED) |
| `jonas.weber` | terms and opening | APPROVED saver, nothing accepted yet |
| `kira.tan` | opened account | ACCOUNT_OPENED saver, consent v3.2, linked payee, account `00-00-00` / `12345678` shown as `**-**-00` / `****5678` |

Sandbox personas for tests: register with an email starting `clean.` (approved), `pep.` (referral), `idfail.` (failed identity referral).

## Flows

- `decideReferral` writes decision, reasons, offer, state, `ReferralDecided` and `DecisionIssued`.
- `requestAccountOpening` queues `ACCOUNT_OPEN`; the runner calls core banking, then creates the account and `AccountOpened`.

## BFF

Schemas `referrals`, `decisions`, `terms`, `payees`, `accounts`; data sources `referrals-api`, `decisions-api`, `terms-api`, `consents-api`, `payees-api`, `funding-api`, `accounts-api`; loaders `decisionsById`, `payeesById` (key `applicationId:payeeId`, one call per application) and `applicationsById` for the queue. `requestAccountOpening` returns `failingGates` as data on 409 `GATE_NOT_PASSED`; `errors.ts` also passes `failingGates` through as `extensions.failingGates`. `ReferralCaseDetail.screening` is its own nullable backend call.

## Notes for later tasks

- Seed changes: `CatalogueSeedTest` no longer has a persona without an application (iris now has one), so that check became "iris has exactly one application".
- `IdentityCheckHandlerTest.passedMovesToScreening...` now accepts SCREENING or later, because the after-commit bus can run the queued screening first.
- `ReferralService` gained list, detail, assign and review; its constructor grew, and `ReferralServiceTest` was updated.
- No new changeset: the tables already exist in changesets 0005, 0006 and 0007.
