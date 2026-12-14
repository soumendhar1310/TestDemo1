import { fireEvent, screen, waitFor } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { IdentityPage } from '../pages/IdentityPage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp, type Responder } from '../test/render';

function statusOf(state: string, extra: Record<string, unknown> = {}) {
  return {
    __typename: 'ApplicationStatus',
    applicationId: 'app-3',
    applicationReference: 'APP-48215',
    lifecycleState: state,
    statusLabel: state,
    identityProgress: 'IN_PROGRESS',
    checksProgress: 'NOT_STARTED',
    referralOpen: false,
    replyBy: null,
    checksDelayed: false,
    lastUpdatedAt: '2025-12-13T10:42:00Z',
    ...extra,
  };
}

function identityOf(state: string, verification: string | null) {
  return {
    __typename: 'IdentityStatus',
    applicationId: 'app-3',
    applicationState: state,
    verification: verification
      ? { __typename: 'IdentityVerification', id: 'v1', verificationResult: verification, verifiedAt: null, method: 'DIGITAL', failureClassification: null }
      : null,
    documents: [],
    biometric: null,
  };
}

function page(state: string, verification: string | null, extra: Responder = () => ({ data: {} })) {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: PRINCIPAL });
  return renderApp(
    <Routes>
      <Route path="/apply/:id/identity" element={<IdentityPage />} />
      <Route path="/apply/:id/status" element={<h1>Status page</h1>} />
    </Routes>,
    {
      route: '/apply/app-3/identity',
      responder: (op) => {
        switch (op.operationName) {
          case 'ApplicationStatus':
            return { data: { applicationStatus: statusOf(state) } };
          case 'IdentityStatus':
            return { data: { identityStatus: identityOf(state, verification) } };
          case 'Me':
            return { data: { me: PRINCIPAL } };
          default:
            return extra(op);
        }
      },
    },
  );
}

describe('IdentityPage', () => {
  it('renders every section, the signed-in alert and the status rows', async () => {
    page('DETAILS_CAPTURED', null);
    expect(await screen.findByRole('heading', { name: 'Confirm who you are' })).toBeInTheDocument();
    for (const name of [/^A\. /, /^B\. /, /^C\. /, /^D\. /, 'Your identity status', 'What can happen next', 'Need help?']) {
      expect(screen.getByRole('heading', { name })).toBeInTheDocument();
    }
    expect(screen.getByText(/You are signed in as applicant@test.local/)).toBeInTheDocument();
    expect(screen.getByText('6 to 12 digits. Do not use your date of birth.')).toBeInTheDocument();
    for (const row of ['Sign-in', 'Passcode', 'Biometric', 'Phone check', 'Document']) expect(screen.getByText(row)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Start identity check' })).toBeEnabled();
    expect(screen.queryByText('We could not confirm your identity.')).not.toBeInTheDocument();
    expect(screen.queryByText('Your identity check is still in progress.')).not.toBeInTheDocument();
  });

  it('shows the in-progress alert and Identity pending badge while the backend has no outcome', async () => {
    page('IDENTITY_PENDING', 'PENDING');
    expect(await screen.findByText('Your identity check is still in progress.')).toBeInTheDocument();
    expect(screen.getByText('Identity pending', { selector: 'span.badge' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Start identity check' })).toBeDisabled();
  });

  it('starts the check with an idempotency key', async () => {
    const { calls } = page('DETAILS_CAPTURED', null, (op) =>
      op.operationName === 'StartIdentityCheck'
        ? { data: { startIdentityCheck: { __typename: 'StartIdentityCheckPayload', receipt: { __typename: 'WorkItemReceipt', workItemId: 'w1', workStatus: 'PENDING', applicationState: 'IDENTITY_PENDING' } } } }
        : { data: {} },
    );
    fireEvent.click(await screen.findByRole('button', { name: 'Start identity check' }));
    await waitFor(() => expect(calls.some((c) => c.operationName === 'StartIdentityCheck')).toBe(true));
    const input = (calls.find((c) => c.operationName === 'StartIdentityCheck')?.variables as { input: { idempotencyKey: string; applicationId: string } }).input;
    expect(input.idempotencyKey).toBeTruthy();
    expect(input.applicationId).toBe('app-3');
  });

  it('sets and verifies a passcode, then shows Passcode set', async () => {
    const { calls } = page('DETAILS_CAPTURED', null, (op) => {
      if (op.operationName === 'SetPasscode') return { data: { setPasscode: { __typename: 'SetPasscodePayload', success: true } } };
      if (op.operationName === 'VerifyPasscode') return { data: { verifyPasscode: { __typename: 'VerifyPasscodePayload', success: true } } };
      return { data: {} };
    });
    fireEvent.change(await screen.findByLabelText('Create a passcode'), { target: { value: '123456' } });
    const confirm = screen.getByLabelText('Confirm your passcode');
    fireEvent.change(confirm, { target: { value: '123456' } });
    fireEvent.blur(confirm);
    expect(await screen.findByText('Passcode set')).toBeInTheDocument();
    expect(calls.map((c) => c.operationName)).toEqual(expect.arrayContaining(['SetPasscode', 'VerifyPasscode']));
  });

  it('rejects a short passcode locally with the real rule', async () => {
    const { calls } = page('DETAILS_CAPTURED', null);
    fireEvent.change(await screen.findByLabelText('Create a passcode'), { target: { value: '123' } });
    const confirm = screen.getByLabelText('Confirm your passcode');
    fireEvent.change(confirm, { target: { value: '123' } });
    fireEvent.blur(confirm);
    expect(await screen.findByText('Error: enter 6 to 12 digits, numbers only')).toBeInTheDocument();
    expect(calls.some((c) => c.operationName === 'SetPasscode')).toBe(false);
  });

  it('requests biometric enrolment with a reference and no template', async () => {
    const { calls } = page('DETAILS_CAPTURED', null, (op) =>
      op.operationName === 'EnrolBiometric' ? { data: { enrolBiometric: { __typename: 'EnrolBiometricPayload', biometric: { __typename: 'BiometricEnrolment', id: 'b1', enrolmentStatus: 'ENROLLED' } } } } : { data: {} },
    );
    fireEvent.click(await screen.findByLabelText(/Set up biometric sign-in on this device/));
    expect(await screen.findByText('Enrolment requested', { selector: 'span.badge' })).toBeInTheDocument();
    const input = (calls.find((c) => c.operationName === 'EnrolBiometric')?.variables as { input: Record<string, unknown> }).input;
    expect(input).toMatchObject({ applicantId: 'a1', enrolmentStatus: 'ENROLLED' });
  });

  it('shows the failure alert with referral wording after a failed check and stays on the page', async () => {
    page('MANUAL_REVIEW', 'FAILED');
    expect(await screen.findByText('We could not confirm your identity.')).toBeInTheDocument();
    expect(screen.getByText(/A member of our team will look at your application/)).toBeInTheDocument();
    expect(screen.queryByText('Status page')).not.toBeInTheDocument();
  });

  it('moves on to the status page once screening has begun', async () => {
    page('SCREENING', 'PASSED');
    expect(await screen.findByText('Status page')).toBeInTheDocument();
  });
});
