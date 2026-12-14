# Frontend

React 18 + TypeScript + Vite SPA for the Digital Account Opening journey. The browser talks to the BFF at same-origin `/graphql` only; it has no REST client and no backend address.

## Run

```bash
cd frontend
npm ci
npm run dev          # http://localhost:5173, proxies /graphql to http://localhost:${BFF_PORT:-4000}
```

Needs Node `>=22.12.0`. The BFF and backend must be running (see the repository `README.md`).

## Scripts

| Script | Purpose |
| --- | --- |
| `npm run codegen` | Generates typed GraphQL documents into `src/graphql/__generated__/` (committed) from `../bff/src/schema/**/*.graphql` and `src/graphql/*.ts`. CI fails on any diff. |
| `npm run lint` / `npm run type-check` | ESLint / `tsc -b --noEmit` |
| `npx vitest run` | Unit tests (`src/__tests__`) |
| `npm run build` | Type-check and production build to `dist/` |
| `npx playwright test e2e/smoke_login.spec.ts` | Browser smoke test; `playwright.config.ts` starts backend, BFF and frontend on `E2E_*` ports |

## Layout

- `src/lib/` - `apollo-client.ts` (the one client: auth link, error link, `HttpLink`), `auth-context.tsx` (`useAuth()`), `session.ts` (token in memory + `sessionStorage`)
- `src/graphql/` - named operations (`Login`, `Logout`, `Me`) and generated types
- `src/components/layout/` - shell from the wireframes: utility bar, header, progress steps (derived from the route), footer
- `src/components/ui.tsx` - cards, badges, alerts, buttons, fields; tokens live in `tailwind.config.js`
- `src/App.tsx` - the full route table; pages not built yet render `RoutePendingPage` and are replaced by their own task

## Demo logins

The login page's hint is read at build time from `../backend/dev.env` (`APP_SEED_EMAIL`, `APP_SEED_PASSWORD`, `APP_SEED_ANALYST_EMAIL`, `APP_SEED_ANALYST_PASSWORD`) and is left out of production builds and when that file is absent. Roles are `APPLICANT` and `ANALYST`.

## Environment

See `.env.example`. `BFF_PORT` (dev proxy target, default 4000) is the only variable normally needed; `VITE_GRAPHQL_URL` stays unset except when the BFF is on another public origin.
