import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const APP = '66666666-6666-4666-8666-666666666666';
const PRODUCT = '33333333-3333-4333-8333-333333333333';
const TERMS = '22222222-2222-4222-8222-222222222222';
const D1 = '22222222-2222-4222-8222-aaaaaaaaaaaa';

const terms = {
  termsVersionId: TERMS,
  productId: PRODUCT,
  versionNumber: 'v3.2',
  effectiveFrom: '2025-11-01',
  termsArtifactReference: 'docs/saver-terms-v3.2',
  disclosures: [
    {
      disclosureVersionId: D1,
      disclosureKind: 'CONSUMER_DUTY',
      title: 'Fair value',
      versionLabel: 'v1',
      displayOrder: 1,
      isRequired: true,
      artifactReference: 'docs/fair-value',
    },
  ],
};

describe('currentTerms', () => {
  it('returns the single current terms version with its ordered disclosures', async () => {
    const h = harness(() => jsonResponse(200, terms));
    const res = await h.run(
      `query { currentTerms(productId: "${PRODUCT}") { termsVersionId versionNumber disclosures { title displayOrder isRequired } } }`,
      { headers: { authorization: 'Bearer tok' } },
    );
    expect(res.errors).toBeUndefined();
    expect(res.data?.currentTerms).toEqual({
      termsVersionId: TERMS,
      versionNumber: 'v3.2',
      disclosures: [{ title: 'Fair value', displayOrder: 1, isRequired: true }],
    });
    expect(h.calls[0]?.url).toBe(`http://backend.test:8080/api/v1/products/${PRODUCT}/current-terms`);
    expect(h.calls[0]?.headers.authorization).toBe('Bearer tok');
  });
});

describe('acceptTerms', () => {
  const MUTATION = `mutation A($input: AcceptTermsInput!) {
    acceptTerms(input: $input) { consent { id termsAccepted marketingOptIn consentedAt evidence { acceptanceOutcome } } } }`;
  const input = {
    applicationId: APP,
    termsVersionId: TERMS,
    termsAccepted: true,
    acceptedDisclosureVersionIds: [D1],
    marketingOptIn: false,
    channel: 'WEB',
    idempotencyKey: 'key-abcdefgh',
  };

  it('sends the key as a header and keeps marketing separate', async () => {
    const h = harness((call, body) => {
      expect(call.headers['idempotency-key']).toBe('key-abcdefgh');
      expect(JSON.parse(body ?? '{}')).toEqual({
        termsVersionId: TERMS,
        termsAccepted: true,
        acceptedDisclosureVersionIds: [D1],
        marketingOptIn: false,
        channel: 'WEB',
      });
      return jsonResponse(201, {
        id: 'c1',
        applicationId: APP,
        termsVersionId: TERMS,
        consentedAt: '2026-01-09T09:00:00Z',
        termsAccepted: true,
        marketingOptIn: false,
        channel: 'WEB',
        evidence: [{ id: 'e1', disclosureVersionId: D1, presentedAt: '2026-01-09T09:00:00Z', acceptedAt: '2026-01-09T09:00:00Z', acceptanceOutcome: 'ACCEPTED' }],
      });
    });
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.acceptTerms).toMatchObject({ consent: { termsAccepted: true, marketingOptIn: false, evidence: [{ acceptanceOutcome: 'ACCEPTED' }] } });
    expect(h.calls).toHaveLength(1);
  });

  it('maps TERMS_VERSION_NOT_CURRENT to CONFLICT and does not retry the write', async () => {
    const h = harness(() => problemResponse(409, { code: 'TERMS_VERSION_NOT_CURRENT', detail: 'The terms have changed' }));
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'TERMS_VERSION_NOT_CURRENT' });
    expect(h.calls).toHaveLength(1);
  });
});

describe('openingReadiness, account and requestAccountOpening', () => {
  it('lists the six gates in the order the backend returns them', async () => {
    const gates = ['IDENTITY_PASSED', 'SANCTIONS_PASSED', 'REFERRAL_RESOLVED', 'CURRENT_TERMS_ACCEPTED', 'ALL_DISCLOSURES_EVIDENCED', 'COP_RECORDED_WHERE_LINKED'];
    const h = harness(() =>
      jsonResponse(200, {
        applicationId: APP,
        lifecycleState: 'APPROVED',
        gates: gates.map((gate, i) => ({ gate, passed: i !== 3, ...(i === 3 ? { reason: 'The current terms have not been accepted.' } : {}) })),
        openingAllowed: false,
      }),
    );
    const res = await h.run(`query { openingReadiness(applicationId: "${APP}") { openingAllowed gates { gate passed reason } } }`);
    expect(res.errors).toBeUndefined();
    const readiness = res.data?.openingReadiness as { gates: { gate: string }[]; openingAllowed: boolean };
    expect(readiness.gates.map((g) => g.gate)).toEqual(gates);
    expect(readiness.openingAllowed).toBe(false);
  });

  it('exposes failing gates as data when the backend answers GATE_NOT_PASSED', async () => {
    const h = harness(() =>
      problemResponse(409, { code: 'GATE_NOT_PASSED', detail: 'One or more required checks have not passed', failingGates: ['IDENTITY_PASSED', 'CURRENT_TERMS_ACCEPTED'] }),
    );
    const res = await h.run(
      `mutation { requestAccountOpening(input: { applicationId: "${APP}", applicationVersion: 4, idempotencyKey: "key-abcdefgh" }) { failingGates receipt { workItemId } } }`,
    );
    expect(res.errors).toBeUndefined();
    expect(res.data?.requestAccountOpening).toEqual({ failingGates: ['IDENTITY_PASSED', 'CURRENT_TERMS_ACCEPTED'], receipt: null });
    expect(h.calls).toHaveLength(1);
  });

  it('returns the receipt when opening is queued', async () => {
    const h = harness((call, body) => {
      expect(call.headers['idempotency-key']).toBe('key-abcdefgh');
      expect(JSON.parse(body ?? '{}')).toEqual({ applicationVersion: 4 });
      return jsonResponse(202, {
        workItemId: '77777777-7777-4777-8777-777777777777',
        workType: 'ACCOUNT_OPEN',
        workStatus: 'PENDING',
        applicationId: APP,
        applicationState: 'APPROVED',
        correlationId: 'corr-0123456789',
        acceptedAt: '2026-01-09T09:00:00Z',
      });
    });
    const res = await h.run(
      `mutation { requestAccountOpening(input: { applicationId: "${APP}", applicationVersion: 4, idempotencyKey: "key-abcdefgh" }) { failingGates receipt { workType applicationState } } }`,
    );
    expect(res.data?.requestAccountOpening).toEqual({ failingGates: [], receipt: { workType: 'ACCOUNT_OPEN', applicationState: 'APPROVED' } });
  });

  it('other conflicts are still errors', async () => {
    const h = harness(() => problemResponse(409, { code: 'INVALID_STATE_TRANSITION', detail: 'not approved' }));
    const res = await h.run(
      `mutation { requestAccountOpening(input: { applicationId: "${APP}", applicationVersion: 4, idempotencyKey: "key-abcdefgh" }) { failingGates } }`,
    );
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'INVALID_STATE_TRANSITION' });
  });

  it('account is null until opened and shows only masked identifiers after', async () => {
    const missing = harness(() => problemResponse(404, { code: 'NOT_FOUND', detail: 'The account has not been opened yet' }));
    expect((await missing.run(`query { account(applicationId: "${APP}") { id } }`)).data?.account).toBeNull();
    const opened = harness(() =>
      jsonResponse(200, {
        id: 'acc1',
        applicationId: APP,
        productId: PRODUCT,
        accountStatus: 'OPEN',
        openedAt: '2026-01-09T09:00:00Z',
        identifiers: [
          { id: 'i1', identifierType: 'ACCOUNT_NUMBER', maskedValue: '****5678', identifierStatus: 'ISSUED', issuedAt: '2026-01-09T09:00:00Z' },
          { id: 'i2', identifierType: 'SORT_CODE', maskedValue: '**-**-00', identifierStatus: 'ISSUED', issuedAt: '2026-01-09T09:00:00Z' },
        ],
      }),
    );
    const res = await opened.run(`query { account(applicationId: "${APP}") { accountStatus identifiers { identifierType maskedValue } } }`);
    expect(JSON.stringify(res.data)).toContain('****5678');
    expect(JSON.stringify(res.data)).not.toContain('12345678');
  });
});
