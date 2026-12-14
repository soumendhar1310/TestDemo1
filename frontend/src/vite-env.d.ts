/// <reference types="vite/client" />

interface SeedLogin {
  loginName: string;
  password: string;
}

/** Injected by vite.config.ts from backend/dev.env; null in production bundles. */
declare const __SEED_HINT__: { applicant: SeedLogin; analyst: SeedLogin } | null;

interface ImportMetaEnv {
  readonly VITE_GRAPHQL_URL?: string;
}
