import { describe, expect, it } from 'vitest';
import { ConfigError, parseConfig } from '../src/config.js';

describe('parseConfig', () => {
  it('applies defaults and freezes the result', () => {
    const config = parseConfig({ BACKEND_URL: 'http://backend:8080/' });
    expect(config).toMatchObject({
      port: 4000,
      backendUrl: 'http://backend:8080',
      logLevel: 'info',
      backendTimeoutMs: 10_000,
      depthLimit: 10,
      isProduction: false,
    });
    expect(config.corsOrigins).toEqual([]);
    expect(Object.isFrozen(config)).toBe(true);
    expect(Object.isFrozen(config.corsOrigins)).toBe(true);
  });

  it('fails naming BACKEND_URL when it is missing', () => {
    expect(() => parseConfig({})).toThrow(ConfigError);
    expect(() => parseConfig({})).toThrow(/BACKEND_URL/);
  });

  it('rejects an invalid URL, port and log level', () => {
    expect(() => parseConfig({ BACKEND_URL: 'not a url' })).toThrow(/BACKEND_URL/);
    expect(() => parseConfig({ BACKEND_URL: 'http://b', PORT: '99999' })).toThrow(/PORT/);
    expect(() => parseConfig({ BACKEND_URL: 'http://b', LOG_LEVEL: 'loud' })).toThrow(/LOG_LEVEL/);
  });

  it('splits CORS_ORIGINS and reads production mode', () => {
    const config = parseConfig({
      BACKEND_URL: 'http://b',
      CORS_ORIGINS: 'https://a.test, https://b.test,',
      NODE_ENV: 'production',
    });
    expect(config.corsOrigins).toEqual(['https://a.test', 'https://b.test']);
    expect(config.isProduction).toBe(true);
  });
});
