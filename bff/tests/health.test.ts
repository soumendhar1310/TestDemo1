import type { AddressInfo } from 'node:net';
import http from 'node:http';
import express from 'express';
import { afterEach, describe, expect, it } from 'vitest';
import { healthRouter } from '../src/health.js';
import { jsonResponse, testConfig } from './helpers.js';

const servers: http.Server[] = [];

async function start(fetchFn: typeof fetch): Promise<string> {
  const app = express();
  app.use(healthRouter(testConfig(), fetchFn));
  const server = http.createServer(app);
  servers.push(server);
  await new Promise<void>((resolve) => server.listen(0, '127.0.0.1', resolve));
  return `http://127.0.0.1:${(server.address() as AddressInfo).port}`;
}

afterEach(async () => {
  await Promise.all(servers.splice(0).map((s) => new Promise((resolve) => s.close(resolve))));
});

describe('health endpoints', () => {
  it('GET /health is liveness and never calls the backend', async () => {
    let called = false;
    const base = await start((async () => {
      called = true;
      return jsonResponse(200, {});
    }) as typeof fetch);
    const res = await globalThis.fetch(`${base}/health`);
    expect(res.status).toBe(200);
    expect(await res.json()).toEqual({ status: 'UP' });
    expect(called).toBe(false);
  });

  it('GET /health/ready is UP when the backend readiness is 200', async () => {
    const urls: string[] = [];
    const base = await start((async (url: string) => {
      urls.push(url);
      return jsonResponse(200, { status: 'UP' });
    }) as unknown as typeof fetch);
    const res = await globalThis.fetch(`${base}/health/ready`);
    expect(res.status).toBe(200);
    expect(urls).toEqual(['http://backend.test:8080/actuator/health/readiness']);
  });

  it('GET /health/ready is 503 when the backend is not ready', async () => {
    const base = await start((async () => jsonResponse(503, { status: 'DOWN' })) as typeof fetch);
    expect((await globalThis.fetch(`${base}/health/ready`)).status).toBe(503);
  });

  it('GET /health/ready is 503 when the backend is unreachable', async () => {
    const base = await start((async () => {
      throw new TypeError('fetch failed');
    }) as typeof fetch);
    const res = await globalThis.fetch(`${base}/health/ready`);
    expect(res.status).toBe(503);
    expect(await res.json()).toMatchObject({ status: 'DOWN' });
  });
});
