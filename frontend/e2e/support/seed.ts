import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));

/** Parses backend/dev.env, the single source of the seed credentials and the test JWT secret. */
export function readDevEnv(): Record<string, string> {
  const text = readFileSync(resolve(here, '../../../backend/dev.env'), 'utf8');
  const out: Record<string, string> = {};
  for (const line of text.split(/\r?\n/)) {
    const m = /^\s*([A-Z0-9_]+)\s*=(.*)$/.exec(line);
    if (m) out[m[1]] = m[2].trim();
  }
  return out;
}

const env = readDevEnv();

export const seed = {
  applicant: { loginName: env.APP_SEED_EMAIL, password: env.APP_SEED_PASSWORD },
  analyst: { loginName: env.APP_SEED_ANALYST_EMAIL, password: env.APP_SEED_ANALYST_PASSWORD },
  jwtSecret: env.JWT_SECRET_KEY,
};
