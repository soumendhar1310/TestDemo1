# BFF (Apollo Server 5)

Stateless GraphQL facade at `POST /graphql` for the onboarding frontend. It calls the Spring backend over REST only, opens no database connection and holds no business rules or secrets.

This task ships the auth slice: `login` and `logout` mutations and the `me` query. Later tasks add one `schema/<domain>.graphql`, one `resolvers/<domain>.resolvers.ts` and one `datasources/<domain>-api.ts` each.

## Run standalone

Requires Node >= 22.12 and a reachable backend (`BACKEND_URL`, no default).

```bash
cd bff
npm ci
BACKEND_URL=http://localhost:8080 npm run dev            # watch mode, loads .env if present
# or built:
npm run build && BACKEND_URL=http://localhost:8080 npm start
```

Check it:

```bash
curl -s localhost:4000/health                 # {"status":"UP"} (liveness)
curl -s localhost:4000/health/ready           # 200 only when the backend's /actuator/health/readiness is 200
curl -s -X POST localhost:4000/graphql -H 'content-type: application/json' \
  -d '{"query":"mutation { login(input:{loginName:\"amara.okafor\",password:\"Demo-Passw0rd!\"}) { token principal { displayName } } }"}'
```

Seed logins come from `backend/dev.env`. Introspection and the landing page are on unless `NODE_ENV=production`.

## Configuration

Every variable, whether it is required, its default and where the value comes from is in `.env.example`. Invalid or missing values stop the process at startup with a message naming them.

## Scripts

| Script | Purpose |
|---|---|
| `npm run codegen` | `backend/openapi.json` -> `src/__generated__/backend.ts`; `src/schema/*.graphql` -> `src/__generated__/resolvers.ts`. Both are committed; CI fails on a diff. |
| `npm run lint` / `npm run type-check` | ESLint (no `any`) / `tsc --noEmit` |
| `npm test` | `vitest run`, also writes `vitest.xml` (JUnit) |
| `npm run build` | compile to `dist/` and copy the SDL |
| `npm start` | `node dist/index.js` |

## Behaviour worth knowing

- Backend status to `extensions.code` lives only in `src/errors.ts` (400 BAD_USER_INPUT with `fieldErrors`, 401 UNAUTHENTICATED, 403 FORBIDDEN, 404 NOT_FOUND, 409 CONFLICT, 429 RATE_LIMITED, 5xx/timeout INTERNAL_SERVER_ERROR with a generic message). `backendCode` and `correlationId` pass through.
- Only `Authorization`, `X-Correlation-ID`, `traceparent`, `X-Forwarded-For`, `Accept-Language` and `Idempotency-Key` are forwarded to the backend. A GET is retried once on a connection error; writes are never retried.
- CSRF prevention on, HTTP batching off, body size and depth limits, one log line per operation (no variables or tokens).
- `SIGTERM` stops accepting connections and drains in-flight requests. There is no WebSocket server.

## Container

`Dockerfile` builds from this directory (`docker build -t onboarding-bff bff`), runs as a non-root user and listens on 4000.
