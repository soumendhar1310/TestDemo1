import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const principal = {
  userId: '11111111-1111-4111-8111-111111111111',
  loginName: 'amara.okafor',
  displayName: 'Amara Okafor',
  principalType: 'APPLICANT',
  roles: ['APPLICANT'],
  applicantId: '22222222-2222-4222-8222-222222222222',
};

const LOGIN = `mutation Login($input: LoginInput!) {
  login(input: $input) { token tokenType expiresAt principal { userId loginName displayName principalType roles applicantId analystId } }
}`;

describe('login', () => {
  it('returns the payload and posts exactly one backend write', async () => {
    const h = harness(() =>
      jsonResponse(200, {
        token: 'tok-abc',
        tokenType: 'Bearer',
        expiresAt: '2030-01-01T00:00:00Z',
        principal,
      }),
    );
    const res = await h.run(LOGIN, { variables: { input: { loginName: 'amara.okafor', password: 'pw' } } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.login).toMatchObject({
      token: 'tok-abc',
      tokenType: 'Bearer',
      principal: { loginName: 'amara.okafor', roles: ['APPLICANT'], analystId: null },
    });
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]).toMatchObject({ method: 'POST', url: 'http://backend.test:8080/api/v1/auth/login' });
  });

  it('maps a bad login to UNAUTHENTICATED with backendCode and correlationId', async () => {
    const h = harness(() =>
      problemResponse(401, { code: 'INVALID_CREDENTIALS', detail: 'Invalid credentials', correlationId: 'backend-corr-1' }),
    );
    const res = await h.run(LOGIN, { variables: { input: { loginName: 'a', password: 'b' } } });
    expect(res.errors?.[0]?.extensions).toMatchObject({
      code: 'UNAUTHENTICATED',
      backendCode: 'INVALID_CREDENTIALS',
      correlationId: 'backend-corr-1',
    });
  });

  it('maps rate limiting to RATE_LIMITED', async () => {
    const h = harness(() => problemResponse(429, { code: 'RATE_LIMITED', detail: 'Too many attempts' }));
    const res = await h.run(LOGIN, { variables: { input: { loginName: 'a', password: 'b' } } });
    expect(res.errors?.[0]?.extensions?.code).toBe('RATE_LIMITED');
  });

  it('maps a backend 400 to BAD_USER_INPUT with fieldErrors', async () => {
    const h = harness(() =>
      problemResponse(400, {
        code: 'VALIDATION_FAILED',
        detail: 'The request is not valid',
        errors: [{ field: 'loginName', code: 'NotBlank', message: 'must not be blank' }],
      }),
    );
    const res = await h.run(LOGIN, { variables: { input: { loginName: '', password: 'b' } } });
    expect(res.errors?.[0]?.extensions).toMatchObject({
      code: 'BAD_USER_INPUT',
      fieldErrors: [{ field: 'loginName', message: 'must not be blank' }],
    });
  });

  it('hides backend detail on a 500', async () => {
    const h = harness(() => problemResponse(500, { code: 'INTERNAL', detail: 'stack trace here' }));
    const res = await h.run(LOGIN, { variables: { input: { loginName: 'a', password: 'b' } } });
    expect(res.errors?.[0]?.extensions?.code).toBe('INTERNAL_SERVER_ERROR');
    expect(res.errors?.[0]?.message).not.toContain('stack trace');
    expect(h.calls).toHaveLength(1);
  });
});

describe('header forwarding allow-list', () => {
  it('forwards allow-listed headers and drops cookies and arbitrary headers', async () => {
    const h = harness(() => jsonResponse(200, principal));
    const res = await h.run('{ me { loginName } }', {
      headers: {
        authorization: 'Bearer tok-abc',
        'x-correlation-id': 'client-corr-123',
        traceparent: '00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01',
        'accept-language': 'en-GB',
        'idempotency-key': 'idem-1',
        cookie: 'session=secret',
        'x-evil': 'yes',
      },
    });
    expect(res.errors).toBeUndefined();
    expect(res.data?.me).toEqual({ loginName: 'amara.okafor' });
    const sent = h.calls[0]?.headers ?? {};
    expect(sent).toMatchObject({
      authorization: 'Bearer tok-abc',
      'x-correlation-id': 'client-corr-123',
      'accept-language': 'en-GB',
      'idempotency-key': 'idem-1',
    });
    expect(sent.traceparent).toBeDefined();
    expect(sent.cookie).toBeUndefined();
    expect(sent['x-evil']).toBeUndefined();
  });

  it('generates a correlation id and sets the client address when none is supplied', async () => {
    const h = harness(() => jsonResponse(200, principal));
    await h.run('{ me { loginName } }');
    const sent = h.calls[0]?.headers ?? {};
    expect(sent['x-correlation-id']).toMatch(/^[0-9a-f-]{36}$/);
    expect(sent['x-forwarded-for']).toBe('203.0.113.9');
    expect(sent.authorization).toBeUndefined();
  });

  it('replaces a malformed inbound correlation id', async () => {
    const h = harness(() => jsonResponse(200, principal));
    await h.run('{ me { loginName } }', { headers: { 'x-correlation-id': 'bad id\nwith newline' } });
    expect(h.calls[0]?.headers['x-correlation-id']).toMatch(/^[0-9a-f-]{36}$/);
  });
});

describe('me and logout', () => {
  it('maps an expired session on me to UNAUTHENTICATED', async () => {
    const h = harness(() => problemResponse(401, { code: 'UNAUTHENTICATED' }));
    const res = await h.run('{ me { loginName } }');
    expect(res.errors?.[0]?.extensions?.code).toBe('UNAUTHENTICATED');
  });

  it('logout makes one POST and reports success on 204', async () => {
    const h = harness(() => jsonResponse(204));
    const res = await h.run('mutation { logout { success } }', { headers: { authorization: 'Bearer tok-abc' } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.logout).toEqual({ success: true });
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]).toMatchObject({ method: 'POST', url: 'http://backend.test:8080/api/v1/auth/logout' });
  });

  it('fails with an internal error when the backend omits a required field', async () => {
    const h = harness(() => jsonResponse(200, { loginName: 'x' }));
    const res = await h.run('{ me { loginName } }');
    expect(res.errors?.[0]?.extensions?.code).toBe('INTERNAL_SERVER_ERROR');
  });
});

describe('server hardening', () => {
  it('rejects operations deeper than the limit', async () => {
    const h = harness(() => jsonResponse(200, principal), { GRAPHQL_DEPTH_LIMIT: '1' });
    const res = await h.run('{ me { loginName } }');
    expect(res.errors?.[0]?.message).toMatch(/depth/i);
    expect(h.calls).toHaveLength(0);
  });

  it('serves introspection outside production', async () => {
    const h = harness(() => jsonResponse(200, principal));
    const res = await h.run('{ __schema { queryType { name } } }');
    expect(res.errors).toBeUndefined();
  });

  it('disables introspection in production', async () => {
    const h = harness(() => jsonResponse(200, principal), { NODE_ENV: 'production' });
    const res = await h.run('{ __schema { queryType { name } } }');
    expect(res.errors?.length).toBeGreaterThan(0);
  });
});
