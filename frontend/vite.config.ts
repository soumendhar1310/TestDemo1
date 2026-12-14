import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import react from '@vitejs/plugin-react';
import { defineConfig, loadEnv } from 'vite';

/** Parses KEY=VALUE lines of the committed backend/dev.env, the one source of the seed credentials. */
function readDevEnv(): Record<string, string> {
  try {
    const text = readFileSync(resolve(process.cwd(), '../backend/dev.env'), 'utf8');
    const out: Record<string, string> = {};
    for (const line of text.split(/\r?\n/)) {
      const m = /^\s*([A-Z0-9_]+)\s*=(.*)$/.exec(line);
      if (m) out[m[1]] = m[2].trim();
    }
    return out;
  } catch {
    return {};
  }
}

export default defineConfig(({ mode }) => {
  // '' loads every variable, including the process environment start.sh / Playwright set.
  const env = loadEnv(mode, process.cwd(), '');
  const seed = readDevEnv();
  // The demo-login hint is a development aid only; production bundles carry no credentials.
  const showHint = mode !== 'production' && seed.APP_SEED_ENABLED === 'true';
  return {
    plugins: [react()],
    define: {
      __SEED_HINT__: JSON.stringify(
        showHint
          ? {
              applicant: { loginName: seed.APP_SEED_EMAIL ?? '', password: seed.APP_SEED_PASSWORD ?? '' },
              analyst: { loginName: seed.APP_SEED_ANALYST_EMAIL ?? '', password: seed.APP_SEED_ANALYST_PASSWORD ?? '' },
            }
          : null,
      ),
    },
    server: {
      port: 5173,
      proxy: {
        '/api': { target: `http://localhost:${env.BACKEND_PORT || 8080}`, changeOrigin: false },
        // No `rewrite`: the BFF serves /graphql at that exact path.
        '/graphql': { target: `http://localhost:${env.BFF_PORT || 4000}`, changeOrigin: false },
      },
    },
  };
});
