import { describe, expect, it } from 'vitest';
import { harness, jsonResponse, problemResponse } from './helpers.js';

const APP = '66666666-6666-4666-8666-666666666666';
const APPLICANT = '55555555-5555-4555-8555-555555555555';
const WORK = '77777777-7777-4777-8777-777777777777';

const receipt = {
  workItemId: WORK,
  workType: 'IDENTITY_CHECK',
  workStatus: 'PENDING',
  applicationId: APP,
  applicationState: 'IDENTITY_PENDING',
  correlationId: 'corr-0123456789',
  acceptedAt: '2025-12-09T10:00:00Z',
};

const document = {
  id: '88888888-8888-4888-8888-888888888888',
  identityVerificationId: '99999999-9999-4999-8999-999999999999',
  documentType: 'PASSPORT',
  expiryDate: '2031-01-01',
  captureReference: 'vault/doc-1',
  validationStatus: 'RECEIVED',
  capturedAt: '2025-12-09T10:00:00Z',
};

describe('startIdentityCheck', () => {
  const MUTATION = `mutation Start($input: StartIdentityCheckInput!) {
    startIdentityCheck(input: $input) { receipt { workItemId workType workStatus applicationState correlationId } }
  }`;

  it('posts to identity-checks with the idempotency key and returns the receipt', async () => {
    const h = harness(() => jsonResponse(202, receipt));
    const res = await h.run(MUTATION, {
      variables: { input: { applicationId: APP, idempotencyKey: 'key-abcdefgh' } },
      headers: { authorization: 'Bearer tok' },
    });
    expect(res.errors).toBeUndefined();
    expect(res.data?.startIdentityCheck).toEqual({
      receipt: {
        workItemId: WORK,
        workType: 'IDENTITY_CHECK',
        workStatus: 'PENDING',
        applicationState: 'IDENTITY_PENDING',
        correlationId: 'corr-0123456789',
      },
    });
    expect(h.calls).toHaveLength(1);
    expect(h.calls[0]).toMatchObject({ method: 'POST', url: `http://backend.test:8080/api/v1/applications/${APP}/identity-checks` });
    expect(h.calls[0]?.headers['idempotency-key']).toBe('key-abcdefgh');
    expect(h.calls[0]?.headers.authorization).toBe('Bearer tok');
  });

  it('maps a wrong-state 409 to CONFLICT and does not retry the write', async () => {
    const h = harness(() => problemResponse(409, { code: 'INVALID_STATE_TRANSITION', detail: 'Not now' }));
    const res = await h.run(MUTATION, { variables: { input: { applicationId: APP, idempotencyKey: 'key-abcdefgh' } } });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'CONFLICT', backendCode: 'INVALID_STATE_TRANSITION' });
    expect(h.calls).toHaveLength(1);
  });

  it('maps another applicant to FORBIDDEN', async () => {
    const h = harness(() => problemResponse(403, { code: 'FORBIDDEN' }));
    const res = await h.run(MUTATION, { variables: { input: { applicationId: APP, idempotencyKey: 'key-abcdefgh' } } });
    expect(res.errors?.[0]?.extensions?.code).toBe('FORBIDDEN');
  });
});

describe('submitFallbackDocument', () => {
  const MUTATION = `mutation Doc($input: SubmitFallbackDocumentInput!) {
    submitFallbackDocument(input: $input) { document { documentType validationStatus captureReference } receipt { workType applicationState } }
  }`;
  const input = { applicationId: APP, documentType: 'PASSPORT', expiryDate: '2031-01-01', captureReference: 'vault/doc-1', idempotencyKey: 'key-abcdefgh' };

  it('sends type, expiry and the reference, and the payload includes the receipt', async () => {
    const h = harness((_call, body) => {
      expect(JSON.parse(body ?? '{}')).toEqual({ documentType: 'PASSPORT', expiryDate: '2031-01-01', captureReference: 'vault/doc-1' });
      return jsonResponse(202, { document, workItem: receipt });
    });
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.submitFallbackDocument).toEqual({
      document: { documentType: 'PASSPORT', validationStatus: 'RECEIVED', captureReference: 'vault/doc-1' },
      receipt: { workType: 'IDENTITY_CHECK', applicationState: 'IDENTITY_PENDING' },
    });
    expect(h.calls[0]?.url).toBe(`http://backend.test:8080/api/v1/applications/${APP}/identity-documents`);
    expect(h.calls[0]?.headers['idempotency-key']).toBe('key-abcdefgh');
  });

  it('maps DOCUMENT_EXPIRED to BAD_USER_INPUT with the backend code', async () => {
    const h = harness(() => problemResponse(400, { code: 'DOCUMENT_EXPIRED', detail: 'That document has expired' }));
    const res = await h.run(MUTATION, { variables: { input } });
    expect(res.errors?.[0]?.extensions).toMatchObject({ code: 'BAD_USER_INPUT', backendCode: 'DOCUMENT_EXPIRED' });
  });
});

describe('identityStatus', () => {
  const QUERY = `query Id($applicationId: ID!) {
    identityStatus(applicationId: $applicationId) {
      applicationState
      verification { verificationResult method verifiedAt }
      documents { documentType validationStatus }
      biometric { enrolmentStatus secureStoreReference }
    }
  }`;

  it('returns a null verification when no check has started and never invents a pass', async () => {
    const h = harness(() => jsonResponse(200, { applicationId: APP, applicationState: 'DETAILS_CAPTURED', documents: [] }));
    const res = await h.run(QUERY, { variables: { applicationId: APP } });
    expect(res.errors).toBeUndefined();
    expect(res.data?.identityStatus).toEqual({
      applicationState: 'DETAILS_CAPTURED',
      verification: null,
      documents: [],
      biometric: null,
    });
    expect(h.calls[0]?.method).toBe('GET');
  });

  it('returns the verification, documents and biometric status', async () => {
    const h = harness(() =>
      jsonResponse(200, {
        applicationId: APP,
        applicationState: 'IDENTITY_PENDING',
        verification: { id: WORK, applicationId: APP, verificationResult: 'UNAVAILABLE', method: 'DOCUMENT' },
        documents: [document],
        biometric: { id: WORK, applicantId: APPLICANT, enrolmentStatus: 'ENROLLED', secureStoreReference: 'vault/bio-1', recordedAt: '2025-12-09T10:00:00Z' },
      }),
    );
    const res = await h.run(QUERY, { variables: { applicationId: APP } });
    expect(res.data?.identityStatus).toMatchObject({
      verification: { verificationResult: 'UNAVAILABLE', method: 'DOCUMENT', verifiedAt: null },
      documents: [{ documentType: 'PASSPORT', validationStatus: 'RECEIVED' }],
      biometric: { enrolmentStatus: 'ENROLLED', secureStoreReference: 'vault/bio-1' },
    });
  });
});

describe('passcode and biometric mutations', () => {
  it('setPasscode puts the passcode and reports success on a 204', async () => {
    const h = harness((_call, body) => {
      expect(JSON.parse(body ?? '{}')).toEqual({ passcode: '123456' });
      return jsonResponse(204);
    });
    const res = await h.run('mutation($input: SetPasscodeInput!) { setPasscode(input: $input) { success } }', {
      variables: { input: { passcode: '123456' } },
    });
    expect(res.errors).toBeUndefined();
    expect(res.data?.setPasscode).toEqual({ success: true });
    expect(h.calls[0]).toMatchObject({ method: 'PUT', url: 'http://backend.test:8080/api/v1/auth/passcode' });
  });

  it('verifyPasscode maps a wrong passcode to UNAUTHENTICATED and a limit to RATE_LIMITED', async () => {
    const verify = 'mutation($input: VerifyPasscodeInput!) { verifyPasscode(input: $input) { success } }';
    const wrong = harness(() => problemResponse(401, { code: 'INVALID_CREDENTIALS' }));
    const a = await wrong.run(verify, { variables: { input: { passcode: '000000' } } });
    expect(a.errors?.[0]?.extensions).toMatchObject({ code: 'UNAUTHENTICATED', backendCode: 'INVALID_CREDENTIALS' });
    const limited = harness(() => problemResponse(429, { code: 'RATE_LIMITED' }));
    const b = await limited.run(verify, { variables: { input: { passcode: '000000' } } });
    expect(b.errors?.[0]?.extensions?.code).toBe('RATE_LIMITED');
    expect(wrong.calls[0]?.url).toBe('http://backend.test:8080/api/v1/auth/passcode/verify');
  });

  it('enrolBiometric sends status and reference only', async () => {
    const h = harness((_call, body) => {
      expect(JSON.parse(body ?? '{}')).toEqual({ enrolmentStatus: 'ENROLLED', secureStoreReference: 'vault/bio-1' });
      return jsonResponse(200, { id: WORK, applicantId: APPLICANT, enrolmentStatus: 'ENROLLED', secureStoreReference: 'vault/bio-1', recordedAt: '2025-12-09T10:00:00Z' });
    });
    const res = await h.run(
      'mutation($input: EnrolBiometricInput!) { enrolBiometric(input: $input) { biometric { enrolmentStatus secureStoreReference } } }',
      { variables: { input: { applicantId: APPLICANT, enrolmentStatus: 'ENROLLED', secureStoreReference: 'vault/bio-1' } } },
    );
    expect(res.errors).toBeUndefined();
    expect(res.data?.enrolBiometric).toEqual({ biometric: { enrolmentStatus: 'ENROLLED', secureStoreReference: 'vault/bio-1' } });
    expect(h.calls[0]).toMatchObject({ method: 'PUT', url: `http://backend.test:8080/api/v1/applicants/${APPLICANT}/biometric-enrolment` });
  });
});
