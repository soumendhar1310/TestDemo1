import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const APP = '66666666-6666-4666-8666-666666666666';

const status = (over: Record<string, unknown> = {}) => ({
  applicationId: APP,
  applicationReference: 'APP-48216',
  lifecycleState: 'SCREENING',
  statusLabel: 'Running our checks',
  identityProgress: 'COMPLETED',
  checksProgress: 'IN_PROGRESS',
  referralOpen: false,
  checksDelayed: false,
  lastUpdatedAt: '2025-12-09T10:00:00Z',
  ...over,
});

const QUERY = `query Status($applicationId: ID!) {
  applicationStatus(applicationId: $applicationId) {
    lifecycleState identityProgress checksProgress referralOpen replyBy checksDelayed lastUpdatedAt statusLabel
  }
}`;

describe('applicationStatus', () => {
  it('returns progress states only, straight from the backend', async () => {
    const h = harness(() => jsonResponse(200, status()));
    const res = await h.run(QUERY, { variables: { applicationId: APP }, headers: { authorization: 'Bearer tok' } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.applicationStatus).toEqual({
      lifecycleState: 'SCREENING',
      identityProgress: 'COMPLETED',
      checksProgress: 'IN_PROGRESS',
      referralOpen: false,
      replyBy: null,
      checksDelayed: false,
      lastUpdatedAt: new Date('2025-12-09T10:00:00Z'),
      statusLabel: 'Running our checks',
    });
    expect(h.calls).toEqual([
      expect.objectContaining({ method: 'GET', url: `http://backend.test:8080/api/v1/applications/${APP}/status` }),
    ]);
    expect(h.calls[0]?.headers.authorization).toBe('Bearer tok');
  });

  it('shows replyBy and the delayed flag as the backend reports them', async () => {
    const h = harness(() =>
      jsonResponse(200, status({ lifecycleState: 'MANUAL_REVIEW', checksProgress: 'NEEDS_REVIEW', referralOpen: true, replyBy: '2025-12-12T10:00:00Z', checksDelayed: true })),
    );
    const res = await h.run(QUERY, { variables: { applicationId: APP } });
    expect(res.data?.applicationStatus).toMatchObject({
      checksProgress: 'NEEDS_REVIEW',
      referralOpen: true,
      replyBy: new Date('2025-12-12T10:00:00Z'),
      checksDelayed: true,
    });
  });

  it('exposes no screening or risk field in the schema', async () => {
    const h = harness(() => jsonResponse(200, status()));
    const res = await h.run(`{ __type(name: "ApplicationStatus") { fields { name } } }`);
    const names = ((res.data?.__type as { fields: { name: string }[] }).fields ?? []).map((f) => f.name);
    expect(names).toEqual(
      expect.arrayContaining(['identityProgress', 'checksProgress', 'lifecycleState', 'lastUpdatedAt', 'replyBy', 'checksDelayed']),
    );
    for (const name of names) expect(name).not.toMatch(/risk|rating|match|sanction|pep|trigger|screening/i);
    const mutations = await h.run(`{ __type(name: "Mutation") { fields { name } } }`);
    const mutationNames = ((mutations.data?.__type as { fields: { name: string }[] }).fields ?? []).map((f) => f.name);
    expect(mutationNames.filter((n) => /screening|risk/i.test(n))).toEqual([]);
  });

  it('fails with INTERNAL_SERVER_ERROR when the backend omits a progress field instead of inventing one', async () => {
    const h = harness(() => jsonResponse(200, { applicationId: APP }));
    const res = await h.run(QUERY, { variables: { applicationId: APP } });
    expect(res.errors?.[0]?.extensions?.code).toBe('INTERNAL_SERVER_ERROR');
  });

  it('maps 403 and 404 from the backend', async () => {
    const forbidden = await harness(() => problemResponse(403, { code: 'FORBIDDEN' })).run(QUERY, { variables: { applicationId: APP } });
    expect(forbidden.errors?.[0]?.extensions?.code).toBe('FORBIDDEN');
    const missing = await harness(() => problemResponse(404, { code: 'NOT_FOUND' })).run(QUERY, { variables: { applicationId: APP } });
    expect(missing.errors?.[0]?.extensions?.code).toBe('NOT_FOUND');
  });
});
