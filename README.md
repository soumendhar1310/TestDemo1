# TestDemo1 - Digital Current Account and Savings Onboarding

Applicants open a current or savings account through journey J-01. Delivery chain:
`React/Vite frontend -> Node 22 Apollo BFF (/graphql) -> Java 21 Spring Boot backend (/api/v1) -> one relational DB`
(SQLite locally, PostgreSQL in CI/staging/production).

## Structure

| Path | What |
|---|---|
| `backend/` | Spring Boot 3.5 / Java 21 monolith. Liquibase is the only schema authority. |
| `bff/`, `frontend/` | Added by later tasks. |
| `shared_config.json` | Static, non-secret values shared by tiers (auth storage key only). |

Backend layers (`backend/src/main/java/com/onboarding/account`): `controller`, `service`, `repository`, `model`,
`dto` (records), `mapper`, `event`, `adapter`, `security`, `web`, `exception`, `config`, `seed`, `util`.
Every `@RestController` is mounted under `/api/v1` in one place (`config/WebConfig`).

## Run the backend

Prerequisite: JDK 21. No Maven install needed (wrapper is committed).

```bash
cd backend
set -a; . ./dev.env; set +a          # local config incl. the JWT secret and seed credentials
./mvnw -B -ntp -DskipTests package
java -jar target/onboarding-backend.jar
```

- Health: `http://localhost:8080/actuator/health/readiness`
- API docs (non-production): `http://localhost:8080/swagger-ui.html`, `/v3/api-docs`
- Database: `jdbc:sqlite:./app.db?...` created and migrated by Liquibase at startup; seed runs when
  `APP_SEED_ENABLED=true` (set in `dev.env`).

## Test

```bash
cd backend
./mvnw -B -ntp verify        # unit + integration tests on a throwaway SQLite file under target/
```

`OpenApiExportTest` rewrites `backend/openapi.json`; commit it (CI fails on a diff).

## Seed credentials (single source: `backend/dev.env`)

Local development only; seeding is disabled outside `development`/`local` run modes and is off in staging.

| Persona | Login | Password |
|---|---|---|
| Applicant (primary) | `amara.okafor@demo.local` | `Demo-Passw0rd!` |
| Analyst | `analyst@demo.local` | `Analyst-Passw0rd!` |
| Analyst R. Patel | `r.patel@demo.local` | `Analyst-Passw0rd!` |
| Other applicants (`ben.carter`, `chloe.evans`, `dev.patel`, `unavail.erin.walsh`, `elena.rossi`, `farid.khan`, `grace.liu`, `henry.adeyemi`, `iris.novak`, `jonas.weber`, `kira.tan` `@demo.local`) | `<name>@demo.local` | `Demo-Passw0rd!` |

## Configuration

Every backend variable, with required/default/source, is documented in `backend/.env.example`.
`JWT_SECRET_KEY` is required (>= 32 characters; generate with `openssl rand -hex 32`); `dev.env` carries a
`dev-only-` value that is rejected outside development/local/test.

## Environments

- Local/preview: SQLite (`DATABASE_URL` default), seed and sandbox adapters on.
- CI: SQLite leg and PostgreSQL leg (`INSTANT_JDBC_TYPE=TIMESTAMP_UTC`).
- Staging/production: PostgreSQL, secrets from the environment, seed off, `DOCS_ENABLED=false`.

## Design notes

- SQLite cannot auto-increment a `bigint`; the master changelog defines `autoinc.type`
  (`bigint` on PostgreSQL, `integer` on SQLite) used by the three append-only tables' ids.
