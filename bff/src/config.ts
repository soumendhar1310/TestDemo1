import { z } from 'zod';

const schema = z.object({
  NODE_ENV: z.string().default('development'),
  PORT: z.coerce.number().int().min(0).max(65535).default(4000),
  BACKEND_URL: z.string().url(),
  CORS_ORIGINS: z
    .string()
    .default('')
    .transform((v) =>
      v
        .split(',')
        .map((s) => s.trim())
        .filter((s) => s.length > 0),
    ),
  LOG_LEVEL: z.enum(['fatal', 'error', 'warn', 'info', 'debug', 'trace', 'silent']).default('info'),
  BACKEND_TIMEOUT_MS: z.coerce.number().int().min(100).max(120_000).default(10_000),
  GRAPHQL_DEPTH_LIMIT: z.coerce.number().int().min(1).max(100).default(10),
  BODY_LIMIT: z.string().default('100kb'),
});

export interface Config {
  readonly nodeEnv: string;
  readonly isProduction: boolean;
  readonly port: number;
  readonly backendUrl: string;
  readonly corsOrigins: readonly string[];
  readonly logLevel: z.infer<typeof schema>['LOG_LEVEL'];
  readonly backendTimeoutMs: number;
  readonly depthLimit: number;
  readonly bodyLimit: string;
}

export class ConfigError extends Error {
  constructor(readonly problems: readonly string[]) {
    super(`Invalid BFF configuration:\n - ${problems.join('\n - ')}`);
    this.name = 'ConfigError';
  }
}

/** Parses and freezes the environment. Throws ConfigError; it never reads process.env itself. */
export function parseConfig(env: Readonly<Record<string, string | undefined>>): Config {
  const result = schema.safeParse(env);
  if (!result.success) {
    throw new ConfigError(result.error.issues.map((i) => `${i.path.join('.')}: ${i.message}`));
  }
  const e = result.data;
  return Object.freeze({
    nodeEnv: e.NODE_ENV,
    isProduction: e.NODE_ENV === 'production',
    port: e.PORT,
    backendUrl: e.BACKEND_URL.replace(/\/+$/, ''),
    corsOrigins: Object.freeze([...e.CORS_ORIGINS]),
    logLevel: e.LOG_LEVEL,
    backendTimeoutMs: e.BACKEND_TIMEOUT_MS,
    depthLimit: e.GRAPHQL_DEPTH_LIMIT,
    bodyLimit: e.BODY_LIMIT,
  });
}

/** Process entry helper: prints the problems and exits when the configuration is invalid. */
export function loadConfigOrExit(env: Readonly<Record<string, string | undefined>> = process.env): Config {
  try {
    return parseConfig(env);
  } catch (err) {
    if (err instanceof ConfigError) {
      process.stderr.write(`${err.message}\nSee bff/.env.example for every variable.\n`);
      process.exit(1);
    }
    throw err;
  }
}
