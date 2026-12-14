import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const CASE = '11111111-1111-4111-8111-111111111111';
const CASE2 = '11111111-1111-4111-8111-222222222222';
const APP = '66666666-6666-4666-8666-666666666666';
const APP2 = '66666666-6666-4666-8666-777777777777';
const ANALYST = '44444444-4444-4444-8444-444444444444';

const summary = (id: string, app: string, ref: string) => ({
  id,
  caseReference: ref,
  applicationId: app,
  trigger: 'PEP',
  caseStatus: 'OPEN',
  decisionTargetAt: '2026-01-12T09:00:00Z',
  currentAnalystId: null,
  consentedVulnerabilityMarker: false,
  createdAt: '2026-01-09T09:00:00Z',
  version: 3,
});

const application = (id: string, ref: string) => ({
  id,
  applicationReference: ref,
  applicantId: ANALYST,
  productId: '33333333-3333-4333-8333-333333333333',
  lifecycleState: 'MANUAL_REVIEW',
  startedAt: '2026-01-01T09:00:00Z',
  version: 4,
});

describe('referralQueue', () => {
  const QUERY = `query Q { referralQueue(page: 0, size: 20) {
    totalCount items { caseReference decisionTargetAt version application { applicationReference } } } }`;

  it('maps the page and loads both applications with one batched backend call', async () => {
    const h = harness((call) => {
      if (call.url.includes('/api/v1/referrals')) {
        return jsonResponse(200, {
          items: [summary(CASE, APP, 'RC-1042'), summary(CASE2, APP2, 'RC-1051')],
          page: 0,
          pageSize: 20,
          totalCount: 2,
        });
      }
      if (call.url.includes('/api/v1/applications')) {
        return jsonResponse(200, {
          items: [application(APP, 'APP-1'), application(APP2, 'APP-2')],
          page: 0,
          pageSize: 2,
          totalCount: 2,
        });
      }
      return jsonResponse(404);
    });
    const res = await h.run(QUERY, { headers: { authorization: 'Bearer tok' } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.referralQueue).toMatchObject({
      totalCount: 2,
      items: [
        { caseReference: 'RC-1042', application: { applicationReference: 'APP-1' } },
        { caseReference: 'RC-1051', application: { applicationReference: 'APP-2' } },
      ],
    });
    const applicationCalls = h.calls.filter((c) => c.url.includes('/api/v1/applications'));
    expect(applicationCalls).toHaveLength(1);
    expect(applicationCalls[0]?.url).toContain(`ids=${APP}%2C${APP2}`);
    expect(h.calls.filter((c) => c.url.includes('/api/v1/referrals'))).toHaveLength(1);
  });

  it('passes the filters to the backend', async () => {
    const h = harness(() => jsonResponse(200, { items: [], page: 0, pageSize: 20, totalCount: 0 }));
    await h.run(`query { referralQueue(status: ASSIGNED, trigger: PEP, assignedToMe: true) { totalCount } }`);
    expect(h.calls[0]?.url).toContain('status=ASSIGNED');
    expect(h.calls[0]?.url).toContain('trigger=PEP');
    expect(h.calls[0]?.url).toContain('assignedToMe=true');
  });

  it('maps a 403 for an applicant to FORBIDDEN', async () => {
    const h = harness(() => problemResponse(403, { code: 'FORBIDDEN', detail: 'Only an onboarding analyst can do this' }));
    const res = await h.run(QUERY);
    expect(res.errors?.[0]?.extensions?.code).toBe('FORBIDDEN');
  });
});

describe('referralCase', () => {
  const detail = {
    case: summary(CASE, APP, 'RC-1042'),
    application: application(APP, 'APP-1'),
    assignments: [],
    supportNeeds: [],
    vulnerabilityReviews: [],
    decisions: [],
  };
  const QUERY = `query Q { referralCase(id: "${CASE}") {
    case { caseReference } assignments { id } screening { risk { riskRating } results { screeningType matchOutcome } } } }`;

  it('returns the detail and the screening evidence from a separate call', async () => {
    const h = harness((call) =>
      call.url.endsWith('/screening')
        ? jsonResponse(200, {
            applicationId: APP,
            results: [{ id: 'r1', screeningType: 'PEP', matchOutcome: 'MATCH', resultStatus: 'COMPLETED', screenedAt: '2026-01-09T09:00:00Z' }],
            risk: { id: 'k1', riskRating: 'MEDIUM', requiresEdd: false, assessedAt: '2026-01-09T09:00:00Z' },
          })
        : jsonResponse(200, detail),
    );
    const res = await h.run(QUERY);
    expect(res.errors).toBeUndefined();
    expect(res.data?.referralCase).toMatchObject({
      case: { caseReference: 'RC-1042' },
      screening: { risk: { riskRating: 'MEDIUM' }, results: [{ screeningType: 'PEP', matchOutcome: 'MATCH' }] },
    });
    expect(h.calls).toHaveLength(2);
  });

  it('nulls only the screening field when that call fails', async () => {
    const h = harness((call) =>
      call.url.endsWith('/screening') ? problemResponse(500, { code: 'INTERNAL_ERROR', detail: 'secret' }) : jsonResponse(200, detail),
    );
    const res = await h.run(QUERY);
    expect(res.data?.referralCase).toMatchObject({ case: { caseReference: 'RC-1042' }, screening: null });
    expect(res.errors?.[0]?.extensions?.code).toBe('INTERNAL_SERVER_ERROR');
    expect(res.errors?.[0]?.message).not.toContain('secret');
  });

  it('is null when the case does not exist', async () => {
    const h = harness(() => problemResponse(404, { code: 'NOT_FOUND', detail: 'Referral case not found' }));
    const res = await h.run(QUERY);
    expect(res.data?.referralCase).toBeNull();
  });
});

describe('assign, review, agent and decision mutations', () => {
  it('assignReferralCase posts the version and returns the detail', async () => {
    const h = harness((_call, body) => {
      expect(JSON.parse(body ?? '{}')).toEqual({ analystId: ANALYST, caseVersion: 3, assignmentReason: 'Sector lead' });
      return jsonResponse(201, {
        case: summary(CASE, APP, 'RC-1042'),
        application: application(APP, 'APP-1'),
        assignments: [{ id: 'a1', analystId: ANALYST, assignedAt: '2026-01-09T09:00:00Z', assignedBy: ANALYST }],
        supportNeeds: [],
        vulnerabilityReviews: [],
        decisions: [],
      });
    });
    const res = await h.run(
      `mutation { assignReferralCase(input: { caseId: "${CASE}", analystId: "${ANALYST}", assignmentReason: "Sector lead", caseVersion: 3 }) {
        detail { assignments { id } } } }`,
    );
    expect(res.errors).toBeUndefined();
    expect(h.calls[0]).toMatchObject({ method: 'POST', url: expect.stringContaining(`/referrals/${CASE}/assignments`) });
  });

  it('decideReferral sends the idempotency key header and the reasons, and maps a version conflict', async () => {
    const h = harness((call, body) => {
      expect(call.headers['idempotency-key']).toBe('key-abcdefgh');
      expect(JSON.parse(body ?? '{}')).toMatchObject({ outcome: 'DECLINED', caseVersion: 3, declineReasons: [{ reasonText: 'No match.' }] });
      return problemResponse(409, { code: 'OPTIMISTIC_LOCK_CONFLICT', detail: 'The case changed; reload it and try again' });
    });
    const res = await h.run(
      `mutation { decideReferral(input: { caseId: "${CASE}", outcome: DECLINED, caseVersion: 3,
        declineReasons: [{ reasonText: "No match." }], idempotencyKey: "key-abcdefgh" }) { decision { id } } }`,
    );
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'OPTIMISTIC_LOCK_CONFLICT' });
  });

  it('decideReferral returns the decision, the application and the case', async () => {
    const h = harness(() =>
      jsonResponse(201, {
        decision: {
          id: 'd1',
          applicationId: APP,
          outcome: 'DECLINED',
          decidedAt: '2026-01-09T09:00:00Z',
          basicAccountOffered: true,
          declineReasons: [{ id: 'x', reasonText: 'No match.', displayOrder: 1 }],
          basicAccountOffer: { id: 'o', basicProductId: 'p', offerStatus: 'OFFERED', offeredAt: '2026-01-09T09:00:00Z' },
          decisionSource: 'ANALYST',
        },
        application: { ...application(APP, 'APP-1'), lifecycleState: 'DECLINED' },
        case: { ...summary(CASE, APP, 'RC-1042'), caseStatus: 'DECIDED' },
      }),
    );
    const res = await h.run(
      `mutation { decideReferral(input: { caseId: "${CASE}", outcome: DECLINED, caseVersion: 3,
        declineReasons: [{ reasonText: "No match." }], idempotencyKey: "key-abcdefgh" }) {
        decision { outcome decisionSource basicAccountOffer { offerStatus } } application { lifecycleState } case { caseStatus } } }`,
    );
    expect(res.errors).toBeUndefined();
    expect(res.data?.decideReferral).toEqual({
      decision: { outcome: 'DECLINED', decisionSource: 'ANALYST', basicAccountOffer: { offerStatus: 'OFFERED' } },
      application: { lifecycleState: 'DECLINED' },
      case: { caseStatus: 'DECIDED' },
    });
  });

  it('runAdvisoryAgent returns advisory text only', async () => {
    const h = harness(() =>
      jsonResponse(201, {
        id: 'run1',
        applicationId: APP,
        agentType: 'SCREENING_TRIAGE',
        runStatus: 'COMPLETED',
        startedAt: '2026-01-09T09:00:00Z',
        inputReference: 'application:x',
        citedSource: 'screening_result:run-1',
        outputText: 'All clear. This is advisory only.',
        advisoryOnly: true,
      }),
    );
    const res = await h.run(
      `mutation { runAdvisoryAgent(input: { applicationId: "${APP}", agentType: SCREENING_TRIAGE }) { run { outputText advisoryOnly citedSource } } }`,
    );
    expect(res.data?.runAdvisoryAgent).toEqual({
      run: { outputText: 'All clear. This is advisory only.', advisoryOnly: true, citedSource: 'screening_result:run-1' },
    });
  });
});

describe('decisions', () => {
  const decision = (id: string) => ({
    id,
    applicationId: APP,
    outcome: 'DECLINED',
    decidedAt: '2026-01-09T09:00:00Z',
    basicAccountOffered: false,
    declineReasons: [],
  });

  it('decisions(applicationId) returns the applicant view with no analyst', async () => {
    const h = harness(() => jsonResponse(200, { items: [decision('d1')], page: 0, pageSize: 20, totalCount: 1 }));
    const res = await h.run(`query { decisions(applicationId: "${APP}") { items { outcome analystId decisionSource } } }`);
    expect(res.data?.decisions).toEqual({ items: [{ outcome: 'DECLINED', analystId: null, decisionSource: null }] });
  });

  it('decision(id) batches through decisionsById: two lookups, one backend call', async () => {
    const h = harness(() => jsonResponse(200, { items: [decision('d1'), decision('d2')], page: 0, pageSize: 2, totalCount: 2 }));
    const res = await h.run(`query { a: decision(id: "d1") { id } b: decision(id: "d2") { id } c: decision(id: "d3") { id } }`);
    expect(res.errors).toBeUndefined();
    expect(res.data).toEqual({ a: { id: 'd1' }, b: { id: 'd2' }, c: null });
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]?.url).toContain('ids=d1%2Cd2%2Cd3');
  });
});
