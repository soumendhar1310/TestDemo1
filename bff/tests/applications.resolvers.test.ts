import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const APP = '66666666-6666-4666-8666-666666666666';
const PRODUCT = '33333333-3333-4333-8333-333333333333';

const application = (over: Record<string, unknown> = {}) => ({
  id: APP,
  applicationReference: 'APP-48213',
  applicantId: '55555555-5555-4555-8555-555555555555',
  productId: PRODUCT,
  lifecycleState: 'STARTED',
  startedAt: '2025-12-09T10:00:00Z',
  version: 3,
  ...over,
});

const principal = {
  userId: '11111111-1111-4111-8111-111111111111',
  loginName: 'new@demo.local',
  displayName: 'New Person',
  principalType: 'APPLICANT',
  roles: ['APPLICANT'],
};

const START = `mutation Start($input: StartApplicationInput!) {
  startApplication(input: $input) { restored resumptionToken session { token principal { loginName } } application { id applicationReference lifecycleState version } }
}`;

describe('startApplication', () => {
  it('posts the registration with the idempotency key as a header and returns the session', async () => {
    const h = harness((_call, body) => {
      expect(JSON.parse(body ?? '{}')).toEqual({
        productId: PRODUCT,
        registration: { givenName: 'New', familyName: 'Person', email: 'new@demo.local', password: 'A-long-passw0rd!' },
      });
      return jsonResponse(201, {
        application: application(),
        restored: false,
        resumptionToken: 'resume-token-0123456789',
        session: { token: 'tok-1', tokenType: 'Bearer', expiresAt: '2030-01-01T00:00:00Z', principal },
      });
    });
    const res = await h.run(START, {
      variables: {
        input: {
          productId: PRODUCT,
          idempotencyKey: 'key-abcdefgh',
          registration: { givenName: 'New', familyName: 'Person', email: 'new@demo.local', password: 'A-long-passw0rd!' },
        },
      },
      headers: { 'idempotency-key': 'should-not-win' },
    });
    expect(res.errors).toBeUndefined();
    expect(res.data?.startApplication).toMatchObject({
      restored: false,
      resumptionToken: 'resume-token-0123456789',
      session: { token: 'tok-1', principal: { loginName: 'new@demo.local' } },
      application: { applicationReference: 'APP-48213', lifecycleState: 'STARTED', version: 3 },
    });
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]).toMatchObject({ method: 'POST', url: 'http://backend.test:8080/api/v1/applications' });
    expect(h.calls[0]?.headers['idempotency-key']).toBe('key-abcdefgh');
  });

  it('returns restored true with no session when the applicant is signed in', async () => {
    const h = harness(() => jsonResponse(200, { application: application(), restored: true, resumptionToken: 'resume-token-0123456789' }));
    const res = await h.run(START, { variables: { input: { productId: PRODUCT, idempotencyKey: 'key-abcdefgh' } }, headers: { authorization: 'Bearer tok' } });
    expect(res.data?.startApplication).toMatchObject({ restored: true, session: null });
    expect(h.calls[0]?.headers.authorization).toBe('Bearer tok');
  });

  it('maps a duplicate applicant to CONFLICT with the backend code', async () => {
    const h = harness(() => problemResponse(409, { code: 'DUPLICATE_APPLICANT', detail: 'Sign in instead', correlationId: 'c-1' }));
    const res = await h.run(START, { variables: { input: { productId: PRODUCT, idempotencyKey: 'key-abcdefgh' } } });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'DUPLICATE_APPLICANT' });
  });

  it('does not retry a write that fails', async () => {
    const h = harness(() => problemResponse(500, { code: 'INTERNAL_ERROR' }));
    await h.run(START, { variables: { input: { productId: PRODUCT, idempotencyKey: 'key-abcdefgh' } } });
    expect(h.calls).toHaveLength(1);
  });
});

describe('resumeApplication', () => {
  it('posts the token and returns the new session', async () => {
    const h = harness(() =>
      jsonResponse(200, {
        application: application(),
        restored: true,
        resumptionToken: 'rotated-token-0123456789',
        session: { token: 'tok-2', tokenType: 'Bearer', expiresAt: '2030-01-01T00:00:00Z', principal },
      }),
    );
    const res = await h.run(
      `mutation { resumeApplication(input: { resumptionToken: "old-token-0123456789" }) { restored resumptionToken session { token } } }`,
    );
    expect(res.data?.resumeApplication).toMatchObject({ restored: true, resumptionToken: 'rotated-token-0123456789', session: { token: 'tok-2' } });
    expect(h.calls[0]?.url).toBe('http://backend.test:8080/api/v1/applications/resume');
  });

  it('maps an invalid token to UNAUTHENTICATED', async () => {
    const h = harness(() => problemResponse(401, { code: 'RESUMPTION_TOKEN_INVALID', detail: 'Not valid' }));
    const res = await h.run(`mutation { resumeApplication(input: { resumptionToken: "x" }) { restored } }`);
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'UNAUTHENTICATED', backendCode: 'RESUMPTION_TOKEN_INVALID' });
  });
});

const SAVE = `mutation Save($input: SaveDetailsInput!) {
  saveDetails(input: $input) { application { lifecycleState version } eligibility { isEligible rulesetVersionLabel } }
}`;
const saveInput = (extra: Record<string, unknown> = {}) => ({
  applicationId: APP,
  idempotencyKey: 'key-save-0001',
  applicationVersion: 3,
  eligibilityAnswers: [{ questionCode: 'UK_RESIDENT_18_PLUS', answer: 'true' }],
  personalDetails: { givenName: 'A', familyName: 'B', dateOfBirth: '1990-03-27', phone: '07700900000' },
  addresses: [{ addressLine1: '1 High Street', townCity: 'Leeds', postcode: 'LS1 4AP', countryCode: 'GB', residentFrom: '2018-01-01', isCurrent: true }],
  income: { annualIncomeMinor: 3000000, currencyCode: 'GBP', sourceOfFundsCategory: 'SALARY' },
  declarations: [{ declarationType: 'OWN_BEHALF', declarationVersion: '1.0', isAffirmed: true }],
  ...extra,
});

describe('saveDetails', () => {
  it('puts the details with the idempotency key header and the application version', async () => {
    const h = harness((_call, body) => {
      const sent = JSON.parse(body ?? '{}') as Record<string, unknown>;
      expect(sent.applicationVersion).toBe(3);
      expect(sent).not.toHaveProperty('idempotencyKey');
      return jsonResponse(200, {
        application: application({ lifecycleState: 'DETAILS_CAPTURED', version: 4 }),
        eligibility: { isEligible: true, basicAccountEligible: true, rulesetVersionLabel: 'ELIG-2025.1', assessedAt: '2025-12-09T10:01:00Z' },
      });
    });
    const res = await h.run(SAVE, { variables: { input: saveInput() } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.saveDetails).toMatchObject({
      application: { lifecycleState: 'DETAILS_CAPTURED', version: 4 },
      eligibility: { isEligible: true, rulesetVersionLabel: 'ELIG-2025.1' },
    });
    expect(h.calls[0]).toMatchObject({ method: 'PUT', url: `http://backend.test:8080/api/v1/applications/${APP}/details` });
    expect(h.calls[0]?.headers['idempotency-key']).toBe('key-save-0001');
  });

  it('maps a validation failure to BAD_USER_INPUT with fieldErrors', async () => {
    const h = harness(() =>
      problemResponse(400, { code: 'VALIDATION_FAILED', detail: 'The details are not valid', errors: [{ field: 'addresses[0].postcode', message: 'Enter a full UK postcode, for example LS1 4AP' }] }),
    );
    const res = await h.run(SAVE, { variables: { input: saveInput() } });
    expect(res.errors?.[0]?.extensions).toMatchObject({
      code: 'BAD_USER_INPUT',
      fieldErrors: [{ field: 'addresses[0].postcode', message: 'Enter a full UK postcode, for example LS1 4AP' }],
    });
  });

  it('maps a stale version to CONFLICT', async () => {
    const h = harness(() => problemResponse(409, { code: 'OPTIMISTIC_LOCK_CONFLICT', detail: 'Reload' }));
    const res = await h.run(SAVE, { variables: { input: saveInput() } });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'OPTIMISTIC_LOCK_CONFLICT' });
  });
});

describe('recordSupportNeed', () => {
  it('posts the consented need', async () => {
    const h = harness((_call, body) => {
      expect(JSON.parse(body ?? '{}')).toEqual({ supportNeedCategory: 'LARGE_PRINT', supportNeedNote: 'Large print', consented: true });
      return jsonResponse(201, {
        id: '77777777-7777-4777-8777-777777777777', applicantId: '55555555-5555-4555-8555-555555555555', applicationId: APP,
        supportNeedCategory: 'LARGE_PRINT', supportNeedNote: 'Large print', consented: true, consentedAt: '2025-12-09T10:02:00Z',
      });
    });
    const res = await h.run(
      `mutation { recordSupportNeed(input: { applicationId: "${APP}", supportNeedCategory: LARGE_PRINT, supportNeedNote: "Large print", consented: true }) { marker { id supportNeedCategory consented } } }`,
    );
    expect(res.errors).toBeUndefined();
    expect(res.data?.recordSupportNeed).toMatchObject({ marker: { supportNeedCategory: 'LARGE_PRINT', consented: true } });
  });
});

describe('queries', () => {
  it('returns null for an application that does not exist', async () => {
    const h = harness(() => jsonResponse(200, { items: [], page: 0, pageSize: 1, totalCount: 0 }));
    const res = await h.run(`query { application(id: "${APP}") { id } }`);
    expect(res.errors).toBeUndefined();
    expect(res.data?.application).toBeNull();
  });

  it('lists my applications with the resume card fields', async () => {
    const h = harness((call) =>
      call.url.includes('/products')
        ? jsonResponse(200, { items: [{ id: PRODUCT, productCode: 'X', productType: 'CURRENT', displayName: 'Everyday Current Account', isActive: true }], page: 0, pageSize: 1, totalCount: 1 })
        : jsonResponse(200, { items: [application()], page: 0, pageSize: 20, totalCount: 1 }),
    );
    const res = await h.run(`query { myApplications { totalCount items { applicationReference lifecycleState product { displayName } } } }`);
    expect(res.errors).toBeUndefined();
    expect(res.data?.myApplications).toMatchObject({
      totalCount: 1,
      items: [{ applicationReference: 'APP-48213', lifecycleState: 'STARTED', product: { displayName: 'Everyday Current Account' } }],
    });
  });

  it('restores the captured details', async () => {
    const h = harness(() =>
      jsonResponse(200, {
        applicationId: APP,
        personalDetails: { givenName: 'Chloe', familyName: 'Evans', dateOfBirth: '1992-06-14', phone: '07700900123' },
        addresses: [{ addressLine1: '12 Mill Lane', townCity: 'Leeds', postcode: 'LS1 4AP', countryCode: 'GB', residentFrom: '2019-03-01', isCurrent: true }],
        income: { annualIncomeMinor: 3200000, currencyCode: 'GBP', sourceOfFundsCategory: 'SALARY' },
        declarations: [{ declarationType: 'OWN_BEHALF', declarationVersion: '1.0', isAffirmed: true }],
        eligibility: { isEligible: true, basicAccountEligible: true, rulesetVersionLabel: 'ELIG-2025.1', assessedAt: '2025-12-09T10:01:00Z' },
        supportNeeds: [{ id: '77777777-7777-4777-8777-777777777777', applicantId: APP, applicationId: APP, supportNeedCategory: 'LARGE_PRINT', consented: true, consentedAt: '2025-12-09T10:02:00Z' }],
      }),
    );
    const res = await h.run(
      `query { applicationDetails(applicationId: "${APP}") { personalDetails { givenName dateOfBirth } addresses { postcode isCurrent } income { annualIncomeMinor } eligibility { isEligible } supportNeeds { supportNeedCategory consented } } }`,
    );
    expect(res.errors).toBeUndefined();
    expect(res.data?.applicationDetails).toMatchObject({
      personalDetails: { givenName: 'Chloe', dateOfBirth: '1992-06-14' },
      addresses: [{ postcode: 'LS1 4AP', isCurrent: true }],
      income: { annualIncomeMinor: 3200000 },
      eligibility: { isEligible: true },
      supportNeeds: [{ supportNeedCategory: 'LARGE_PRINT', consented: true }],
    });
  });

  it('maps a 403 to FORBIDDEN', async () => {
    const h = harness(() => problemResponse(403, { code: 'FORBIDDEN', detail: 'You do not have access to this application' }));
    const res = await h.run(`query { applicationDetails(applicationId: "${APP}") { applicationId } }`);
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'FORBIDDEN' });
  });
});
