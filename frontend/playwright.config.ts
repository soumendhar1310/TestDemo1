import { defineConfig } from '@playwright/test';
import { seed } from './e2e/support/seed';

const LOOPBACK = '127.0.0.1';
const backendPort = process.env.E2E_BACKEND_PORT ?? '18080';
const bffPort = process.env.E2E_BFF_PORT ?? '14000';
const frontendPort = process.env.E2E_FRONTEND_PORT ?? '5173';
const databaseUrl = process.env.E2E_DATABASE_URL ?? 'jdbc:sqlite:target/e2e.db?journal_mode=WAL&busy_timeout=5000&foreign_keys=on';
const baseURL = `http://${LOOPBACK}:${frontendPort}`;

const common = { reuseExistingServer: process.env.E2E_REUSE === '1', timeout: 180_000, stdout: 'pipe', stderr: 'pipe' } as const;

export default defineConfig({
  testDir: './e2e',
  retries: 0,
  workers: 1,
  timeout: Number(process.env.E2E_TEST_TIMEOUT ?? 30_000),
  reporter: [['list']],
  use: {
    baseURL,
    actionTimeout: Number(process.env.E2E_ACTION_TIMEOUT ?? 10_000),
    navigationTimeout: Number(process.env.E2E_NAVIGATION_TIMEOUT ?? 15_000),
  },
  webServer: [
    {
      ...common,
      // Builds the jar through the Maven wrapper, then runs it from backend/.
      command: 'node e2e/support/launch-backend.mjs',
      url: `http://${LOOPBACK}:${backendPort}/actuator/health/readiness`,
      env: {
        ...(process.env as Record<string, string>),
        SERVER_PORT: backendPort,
        DATABASE_URL: databaseUrl,
        JWT_SECRET_KEY: seed.jwtSecret,
        APP_ENV: 'development',
        APP_SEED_ENABLED: 'true',
        APP_SEED_EMAIL: seed.applicant.loginName,
        APP_SEED_PASSWORD: seed.applicant.password,
        APP_SEED_ANALYST_EMAIL: seed.analyst.loginName,
        APP_SEED_ANALYST_PASSWORD: seed.analyst.password,
      },
    },
    {
      ...common,
      command: 'npm run build && node dist/index.js',
      cwd: '../bff',
      url: `http://${LOOPBACK}:${bffPort}/health/ready`,
      env: {
        ...(process.env as Record<string, string>),
        PORT: bffPort,
        BACKEND_URL: `http://${LOOPBACK}:${backendPort}`,
      },
    },
    {
      ...common,
      command: `npm run dev -- --host ${LOOPBACK} --port ${frontendPort} --strictPort`,
      url: baseURL,
      env: { ...(process.env as Record<string, string>), BFF_PORT: bffPort },
    },
  ],
});
