import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const APP = '66666666-6666-4666-8666-666666666666';
const P1 = '99999999-9999-4999-8999-111111111111';
const P2 = '99999999-9999-4999-8999-222222222222';

const payee = (id: string, linked: boolean) => ({
  id,
  applicationId: APP,
  payeeName: 'Kira Tan',
  maskedAccountValue: '****5678',
  payeeStatus: linked ? 'LINKED' : 'CHECKED',
  suppliedAt: '2026-01-09T09:00:00Z',
  linked,
  linkedAt: linked ? '2026-01-09T09:00:01Z' : undefined,
  copResult: {
    id: `cop-${id}`,
    payeeId: id,
    resultStatus: 'RECORDED',
    matchClassification: linked ? 'MATCH' : 'CLOSE_MATCH',
    returnedAt: '2026-01-09T09:00:00Z',
  },
});

describe('submitPayee', () => {
  const MUTATION = `mutation S($input: SubmitPayeeInput!) {
    submitPayee(input: $input) { linked payee { id maskedAccountValue payeeStatus copResult { matchClassification } } } }`;
  const input = { applicationId: APP, payeeName: 'Kira Tan', accountValue: '20012345678', idempotencyKey: 'key-abcdefgh' };

  it('sends the account value once with the key and never returns it', async () => {
    const h = harness((call, body) => {
      expect(call.headers['idempotency-key']).toBe('key-abcdefgh');
      expect(JSON.parse(body ?? '{}')).toEqual({ payeeName: 'Kira Tan', accountValue: '20012345678' });
      return jsonResponse(201, { payee: payee(P1, true), linked: true });
    });
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.submitPayee).toEqual({
      linked: true,
      payee: { id: P1, maskedAccountValue: '****5678', payeeStatus: 'LINKED', copResult: { matchClassification: 'MATCH' } },
    });
    expect(JSON.stringify(res.data)).not.toContain('20012345678');
  });

  it('a close match is not linked', async () => {
    const h = harness(() => jsonResponse(201, { payee: payee(P1, false), linked: false }));
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.data?.submitPayee).toMatchObject({ linked: false, payee: { payeeStatus: 'CHECKED', copResult: { matchClassification: 'CLOSE_MATCH' } } });
  });

  it('a 503 from the gateway is a generic error, is not retried and returns no payee', async () => {
    const h = harness(() => problemResponse(503, { code: 'DEPENDENCY_UNAVAILABLE', detail: 'internal gateway detail', correlationId: 'corr-0123456789' }));
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'INTERNAL_SERVER_ERROR', correlationId: 'corr-0123456789' });
    expect(res.errors?.[0]?.message).not.toContain('gateway');
    expect(h.calls).toHaveLength(1);
  });
});

describe('payees query and the payeesById loader', () => {
  it('lists payees with a single backend call, priming the loader instead of calling again', async () => {
    const h = harness(() => jsonResponse(200, { items: [payee(P1, true), payee(P2, false)], page: 0, pageSize: 20, totalCount: 2 }));
    const res = await h.run(`query { payees(applicationId: "${APP}") { id linked payeeStatus } }`);
    expect(res.errors).toBeUndefined();
    expect(res.data?.payees).toEqual([
      { id: P1, linked: true, payeeStatus: 'LINKED' },
      { id: P2, linked: false, payeeStatus: 'CHECKED' },
    ]);
    expect(h.calls).toHaveLength(1);
  });

  it('payeesById batches keys for one application into one `?ids=` call and returns null for a missing id', async () => {
    const h = harness(() => jsonResponse(200, { items: [payee(P1, true), payee(P2, false)], page: 0, pageSize: 2, totalCount: 2 }));
    const ctx = h.context({ authorization: 'Bearer tok' });
    const [a, b, c] = await Promise.all([
      ctx.loaders.payeesById.load(`${APP}:${P1}`),
      ctx.loaders.payeesById.load(`${APP}:${P2}`),
      ctx.loaders.payeesById.load(`${APP}:99999999-9999-4999-8999-333333333333`),
    ]);
    expect(a?.id).toBe(P1);
    expect(b?.id).toBe(P2);
    expect(c).toBeNull();
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]?.url).toContain(`/applications/${APP}/payees`);
    expect(h.calls[0]?.url).toContain('ids=');
  });

  it('payeesById makes one call per application', async () => {
    const OTHER = '66666666-6666-4666-8666-888888888888';
    const h = harness(() => jsonResponse(200, { items: [], page: 0, pageSize: 1, totalCount: 0 }));
    const ctx = h.context();
    await Promise.all([ctx.loaders.payeesById.load(`${APP}:${P1}`), ctx.loaders.payeesById.load(`${OTHER}:${P2}`)]);
    expect(h.calls).toHaveLength(2);
  });
});

describe('submitFunding', () => {
  it('posts the amount in minor units with the key; a missing linked payee is a conflict', async () => {
    const h = harness((call, body) => {
      expect(call.headers['idempotency-key']).toBe('key-abcdefgh');
      expect(JSON.parse(body ?? '{}')).toEqual({ amountMinor: 1000, currencyCode: 'GBP' });
      return problemResponse(409, { code: 'PAYEE_NOT_LINKED', detail: 'Link a payee before adding funding' });
    });
    const res = await h.run(
      `mutation { submitFunding(input: { applicationId: "${APP}", amountMinor: 1000, currencyCode: "GBP", idempotencyKey: "key-abcdefgh" }) { funding { id } } }`,
    );
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'PAYEE_NOT_LINKED' });
  });

  it('returns the funding source', async () => {
    const h = harness(() =>
      jsonResponse(201, { id: 'f1', applicationId: APP, sourceType: 'LINKED_PAYEE_TRANSFER', amountMinor: 1000, currencyCode: 'GBP', fundingStatus: 'SUPPLIED', suppliedAt: '2026-01-09T09:00:00Z' }),
    );
    const res = await h.run(
      `mutation { submitFunding(input: { applicationId: "${APP}", amountMinor: 1000, currencyCode: "GBP", idempotencyKey: "key-abcdefgh" }) { funding { amountMinor fundingStatus } } }`,
    );
    expect(res.data?.submitFunding).toEqual({ funding: { amountMinor: 1000, fundingStatus: 'SUPPLIED' } });
  });
});
