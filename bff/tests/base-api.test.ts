import { describe, expect, it } from 'vitest';
import { AuthApi } from '../src/datasources/auth-api.js';
import { jsonResponse, problemResponse, stubFetch, type Handler } from './helpers.js';

function api(handler: Handler, timeoutMs = 2000): { api: AuthApi; calls: ReturnType<typeof stubFetch>['calls'] } {
  const { fetch, calls } = stubFetch(handler);
  return {
    calls,
    api: new AuthApi({
      baseURL: 'http://backend.test:8080',
      timeoutMs,
      request: { headers: {}, correlationId: 'corr-00000001' },
      dataSource: { fetch: fetch as never },
    }),
  };
}

const connectionError = (): never => {
  throw new TypeError('fetch failed');
};

describe('BaseApi retry rules', () => {
  it('retries a GET once on a connection error and succeeds', async () => {
    let n = 0;
    const { api: a, calls } = api(() => {
      n += 1;
      if (n === 1) return connectionError();
      return jsonResponse(200, { userId: 'u1' });
    });
    await expect(a.me()).resolves.toMatchObject({ userId: 'u1' });
    expect(calls).toHaveLength(2);
  });

  it('gives up after one retry of a GET and reports INTERNAL_SERVER_ERROR', async () => {
    const { api: a, calls } = api(() => connectionError());
    await expect(a.me()).rejects.toMatchObject({ extensions: { code: 'INTERNAL_SERVER_ERROR' } });
    expect(calls).toHaveLength(2);
  });

  it('never retries a write', async () => {
    const { api: a, calls } = api(() => connectionError());
    await expect(a.login({ loginName: 'x', password: 'y' })).rejects.toMatchObject({
      extensions: { code: 'INTERNAL_SERVER_ERROR' },
    });
    expect(calls).toHaveLength(1);
  });

  it('never retries a failing logout POST on a 500', async () => {
    const { api: a, calls } = api(() => problemResponse(500, { code: 'INTERNAL' }));
    await expect(a.logout()).rejects.toMatchObject({ extensions: { code: 'INTERNAL_SERVER_ERROR' } });
    expect(calls).toHaveLength(1);
  });

  it('does not retry a GET that got a response (4xx or 5xx)', async () => {
    const { api: a, calls } = api(() => problemResponse(503, { code: 'DOWN' }));
    await expect(a.me()).rejects.toMatchObject({ extensions: { code: 'INTERNAL_SERVER_ERROR', status: 503 } });
    expect(calls).toHaveLength(1);
  });

  it('does not retry a GET on a timeout', async () => {
    const { api: a, calls } = api(
      (_call) => new Promise<Response>(() => undefined),
      50,
    );
    await expect(a.me()).rejects.toMatchObject({ extensions: { code: 'INTERNAL_SERVER_ERROR' } });
    expect(calls).toHaveLength(1);
  });
});
