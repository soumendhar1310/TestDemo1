# AGENTS.md

Sources: codebase (rules and scope below are inferred from the code). Commands are copied from the files named beside them; they are declared, not run.

## What this is (inferred from the code)

TestDemo1 is a digital current and savings account onboarding product. An applicant picks a product, enters details, completes an identity check, waits for an automated decision (or a referral to an analyst), accepts terms and opens the account (journey J-01). Analysts work a referral queue and record decisions.

Chain: `React/Vite frontend -> Node 22 Apollo BFF (POST /graphql) -> Java 21 Spring Boot backend (/api/v1) -> one relational DB` (SQLite locally; README.md says PostgreSQL in CI/staging/production).

## Layout

| Path | Owns |
|---|---|
| `backend/` | Spring Boot 3.5.16, Java 21 (`backend/pom.xml`), Maven wrapper `backend/mvnw`. Base package `com.onboarding.account`. |
| `backend/src/main/java/com/onboarding/account/` | `controller`, `service`, `repository`, `model`, `dto`, `mapper`, `event`, `adapter`, `security`, `web`, `exception`, `config`, `seed`, `util` |
| `backend/src/main/resources/db/changelog/` | Liquibase master `db.changelog-master.yaml` and `changes/0001`..`0009` |
| `backend/openapi.json` | Exported OpenAPI spec; the BFF types are generated from it |
| `backend/dev.env`, `backend/.env.example` | Local config (dev values) and documented variable list |
| `bff/` | Apollo Server 5 GraphQL facade, Express 5, TypeScript. `src/schema/*.graphql`, `src/resolvers/*.resolvers.ts`, `src/datasources/*-api.ts`, `src/config.ts`, `src/plugins/`, `src/loaders/`, generated code in `src/__generated__/`; tests in `bff/tests/` |
| `frontend/` | React 18, Vite 7, Tailwind 3, Apollo Client, react-router-dom 6. `src/pages`, `src/components/{applications,identity,auth,...}`, `src/lib` (apollo client, auth context, session); unit tests in `src/__tests__`, Playwright in `e2e/` |
| `shared_config.json` | Non-secret values shared by tiers (the auth token storage key) |
| `docker-compose.yml` | Services `backend`, `bff`, `frontend` |
| `start.sh`/`stop.sh` (+ `.bat`) | Local start/stop of all three tiers |
| `tests/e2e/` | `_pipeline_guard.ts` |

Backend adapters (`adapter/`) are ports with `Sandbox*Adapter` implementations: case management, CoP, core banking, event streaming, identity provider, rules engine, screening. Seeders are in `seed/`.

Frontend routes (`frontend/src/App.tsx`): `/login`, `/` and `/apply` (products), `/apply/:id/details|identity|status|terms` (auth required), `/analyst`, `/analyst/queue`, `/analyst/cases/:id` (analyst role required for the last two).

## Run

Clean start of everything (`start.sh`): copies `backend/dev.env` to `backend/.env` if absent, builds the jar with `./mvnw -B -ntp -DskipTests package` if absent, starts the backend, then the BFF (`npm install` / `npm run build` if needed), then the Vite dev server. Logs and pids go to `.run/`. Stop with `./stop.sh`.

| Service | Port (override) | URL |
|---|---|---|
| backend | 8080 (`BACKEND_PORT`) | `/actuator/health/readiness`; `/swagger-ui.html`, `/v3/api-docs` when docs are enabled |
| BFF | 4000 (`BFF_PORT`) | `/health`, `/health/ready`, `POST /graphql` |
| frontend | 5173 (`FRONTEND_PORT`; `START_FRONTEND=0` skips it) | `/` (Vite proxies `/graphql` to the BFF) |

Docker: `docker-compose.yml` publishes backend 8080, bff 4000, frontend 80; the BFF `depends_on` the backend and the frontend on the BFF.

Required tools: JDK 21; Node >= 22.12.0 (`engines` in both `package.json` files).

Per tier (from the files named):
- Backend (README.md): `cd backend && set -a; . ./dev.env; set +a && ./mvnw -B -ntp -DskipTests package && java -jar target/onboarding-backend.jar`. Tests: `./mvnw -B -ntp verify` (unit + integration on a throwaway SQLite file under `target/`).
- BFF (`bff/package.json`): `npm run dev`, `build`, `start`, `lint`, `type-check`, `test` (vitest run), `codegen`. `BACKEND_URL` is required.
- Frontend (`frontend/package.json`): `npm run dev`, `build`, `lint`, `type-check`, `test` (vitest run), `e2e` (playwright test), `codegen`.

## Database and seed data

- Liquibase is the only schema authority; the DB is created and migrated at backend startup. Add a migration as a new `changes/00NN-*.yaml` listed in `db.changelog-master.yaml`. The master defines `autoinc.type` (`bigint` on PostgreSQL, `integer` on SQLite) for the append-only tables' ids.
- Local DB file: `backend/app.db` (git-ignored). Reset by stopping the backend and deleting `backend/app.db*` (inferred; the migration recreates it).
- Seeding runs when `APP_SEED_ENABLED=true` (set in `backend/dev.env`); seeders live in `backend/src/main/java/com/onboarding/account/seed/`. Default personas: primary applicant, two analysts and several other applicants, all `@demo.local` logins. Passwords are defined in `backend/dev.env` (`APP_SEED_PASSWORD`, `APP_SEED_ANALYST_PASSWORD`); README.md lists the logins.
- Backend tests use a throwaway SQLite file under `backend/target/`. Playwright uses `E2E_DATABASE_URL` (default `jdbc:sqlite:target/e2e.db?...`) per `frontend/playwright.config.ts`.

## Configuration (names only)

- Backend (`backend/.env.example`, bound in `config/AppProperties.java`): `APP_ENV`, `SERVER_PORT`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `INSTANT_JDBC_TYPE`, `JWT_SECRET_KEY`, `JWT_TTL_MINUTES`, `APP_SEED_ENABLED`, `APP_SEED_EMAIL`, `APP_SEED_PASSWORD`, `APP_SEED_ANALYST_EMAIL`, `APP_SEED_ANALYST_PASSWORD`, `APP_ADAPTERS_MODE`, `WORK_ITEM_WORKERS`, `WORK_ITEM_POLL_INTERVAL_MS`, `DOCS_ENABLED`. `JWT_SECRET_KEY` is required.
- BFF (`bff/src/config.ts`): `NODE_ENV`, `PORT`, `BACKEND_URL`, `LOG_LEVEL` (set `debug` or `trace` for more logging), `BACKEND_TIMEOUT_MS`, `GRAPHQL_DEPTH_LIMIT`, `BODY_LIMIT`.
- E2E (`frontend/playwright.config.ts`): `E2E_BACKEND_PORT`, `E2E_BFF_PORT`, `E2E_FRONTEND_PORT`, `E2E_DATABASE_URL`, `E2E_REUSE`, `E2E_TEST_TIMEOUT`, `E2E_ACTION_TIMEOUT`, `E2E_NAVIGATION_TIMEOUT`.
- Frontend dev proxy reads `BFF_PORT` (`frontend/vite.config.ts`).

## Rules (all tagged `code`: conventions read from the repo, not decisions)

1. **Mount every `@RestController` under `/api/v1` only through `config/WebConfig.java` (`API_PREFIX`).** Reason: one agreed prefix; a per-controller prefix splits the API. Check: `WebConfig.java`; the OpenAPI export.
2. **Change the schema only with Liquibase changesets.** Reason: Liquibase is the single schema authority for both SQLite and PostgreSQL. Source: `db/changelog`, README.md.
3. **Keep backend layering and dependency direction as enforced by `backend/src/test/java/com/onboarding/account/ArchitectureTest.java`.** Reason: the ArchUnit test fails the build otherwise. Check: `./mvnw -B -ntp verify`.
4. **Call outside systems only through the `adapter/` ports.** Reason: sandbox adapters stand in for them locally and tests rely on that swap. Source: `adapter/`.
5. **The BFF is stateless: no database, REST calls to the backend only, no business rules or secrets.** Reason: all state and rules live in the backend. Source: `bff/package.json` description, `bff/README.md`. One datasource per domain in `bff/src/datasources`, extending `base-api.ts`.
6. **The frontend talks only to the BFF at same-origin `/graphql`.** Reason: the dev proxy and nginx route only that path. Source: `frontend/package.json`, `frontend/vite.config.ts`, `frontend/src/lib/apollo-client.ts`.
7. **After changing backend controllers or DTOs, regenerate and commit `backend/openapi.json`, then run `npm run codegen` in `bff/`.** Reason: `OpenApiExportTest` rewrites the file and the BFF types derive from it; README.md says CI fails on a diff. Check: `./mvnw -B -ntp verify`, then `git diff backend/openapi.json`.
8. **After changing `bff/src/schema/*.graphql` or frontend GraphQL documents, run `npm run codegen` in the matching tier.** Reason: resolver and client types are generated into `src/__generated__` (BFF) and by `frontend/codegen.ts`.
9. **Read BFF environment variables only in `bff/src/config.ts`.** Reason: validation (zod) happens in one place. Check: `bff/tests/config.test.ts`.
10. **Seed data is for development and local runs only; never put real secrets in `dev.env`.** Reason: README.md states seeding is disabled outside `development`/`local` modes and `dev-` JWT secrets are rejected outside development/local/test.
11. **Write mutating registration/requests with an idempotency key** (`frontend/src/components/applications/useIdempotencyKey.ts`; BFF posts it as a header). Reason: the backend stores `IdempotencyRecord`s to dedupe retries.

## Add something

- Endpoint: controller in `controller/` (+ `service`, `repository`, `dto`, `mapper` as needed) -> run backend `verify` to refresh `openapi.json` -> `bff` `npm run codegen` -> add `datasources/<domain>-api.ts`, `schema/<domain>.graphql`, `resolvers/<domain>.resolvers.ts` and register in `resolvers/index.ts` -> frontend `npm run codegen` and the page/component.
- Page: add a component under `frontend/src/pages`, wire a `<Route>` in `frontend/src/App.tsx` (wrap in `RequireAuth`, with `role="ANALYST"` for analyst pages), and add a unit test in `frontend/src/__tests__`.
- Migration: see Database.

## Tests

- Backend: `./mvnw -B -ntp verify` in `backend/`; tests in `backend/src/test/java/com/onboarding/account/`.
- BFF: `npm test` in `bff/` (`bff/vitest.config.ts` writes JUnit XML to `vitest.xml`).
- Frontend unit: `npm test` in `frontend/`; setup file `src/test/setup.ts`.
- Frontend e2e: `npm run e2e` in `frontend/`. `playwright.config.ts` itself starts the backend (`e2e/support/launch-backend.mjs`, which builds the jar through the Maven wrapper), the BFF (`npm run build && node dist/index.js` in `bff/`) and the frontend, on ports 18080 / 14000 / 5173 by default, one worker. It needs JDK 21, Node and installed npm dependencies in `bff/` and `frontend/`. Specs: journeys, one per wireframe step, login and logout.

## Reports and results

- `.verification/vitest.xml` (frontend, 80 tests), `.verification/vitest-bff.xml` (BFF, 110 tests), `.verification/playwright.xml` (e2e, 14 tests): all report 0 failures and 0 skipped. Older runs are in `.verification/archive/`.
- `.pass_summaries/*.md` hold per-pass build and fix notes. `backend/.handoff/TASK-*.md` hold task handoff notes. `.verification/` and `.pass_summaries/` are git-ignored.

## Logs

- `start.sh` writes `.run/backend.log`, `.run/bff.log`, `.run/frontend.log`. BFF log level: `LOG_LEVEL`. Backend logging levels: `logging` section of `backend/src/main/resources/application.yml`.
