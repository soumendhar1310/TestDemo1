import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { TermsPage } from '../pages/TermsPage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp, type Responder } from '../test/render';

const GATES = ['IDENTITY_PASSED', 'SANCTIONS_PASSED', 'REFERRAL_RESOLVED', 'CURRENT_TERMS_ACCEPTED', 'ALL_DISCLOSURES_EVIDENCED', 'COP_RECORDED_WHERE_LINKED'];

interface World {
  allowed: boolean;
  payees: unknown[];
  account: unknown;
  payeeAnswer?: () => ReturnType<Responder>;
  open?: () => ReturnType<Responder>;
}

function copResult(m: string) {
  return { __typename: 'CopResult', id: 'cr', resultStatus: 'RECORDED', matchClassification: m };
}
function payee(m: string, linked: boolean) {
  return { __typename: 'Payee', id: 'p1', payeeName: 'Test Applicant', maskedAccountValue: '****0001', payeeStatus: linked ? 'LINKED' : 'CHECKED', linked, copResult: copResult(m) };
}

function respond(w: World): Responder {
  return (op) => {
    switch (op.operationName) {
      case 'TermsOverview':
        return { data: { application: { __typename: 'Application', id: 'app-1', applicationReference: 'APP-1', lifecycleState: 'APPROVED', version: 2, productId: 'prod', product: { __typename: 'Product', id: 'prod', displayName: 'Easy Access Saver', rateDescription: '4.10% AER', accessTermsText: 'Withdraw online' } } } };
      case 'CurrentTerms':
        return { data: { currentTerms: { __typename: 'CurrentTerms', termsVersionId: 'tv', productId: 'prod', versionNumber: '3.2', effectiveFrom: '2025-11-01', termsArtifactReference: 'terms-3.2', disclosures: [{ __typename: 'DisclosureRef', disclosureVersionId: 'dv1', disclosureKind: 'CONSUMER_DUTY', title: 'What it costs', versionLabel: '1', displayOrder: 1, isRequired: true }] } } };
      case 'Payees':
        return { data: { payees: w.payees } };
      case 'OpeningReadiness':
        return { data: { openingReadiness: { __typename: 'OpeningReadiness', applicationId: 'app-1', lifecycleState: 'APPROVED', openingAllowed: w.allowed, gates: GATES.map((g) => ({ __typename: 'GateResult', gate: g, passed: w.allowed, reason: null })) } } };
      case 'Account':
        return { data: { account: w.account } };
      case 'SubmitPayee':
        return w.payeeAnswer ? w.payeeAnswer() : { data: {} };
      case 'RequestAccountOpening':
        return w.open ? w.open() : { data: {} };
      default:
        return { data: {} };
    }
  };
}

function page(w: World) {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: PRINCIPAL });
  return renderApp(
    <Routes>
      <Route path="/apply/:id/terms" element={<TermsPage pollMs={30} />} />
    </Routes>,
    { route: '/apply/app-1/terms', responder: respond(w) },
  );
}

describe('TermsPage', () => {
  it('shows the terms version and keeps Open my account disabled until readiness allows it', async () => {
    const { calls } = page({ allowed: false, payees: [], account: null });
    expect(await screen.findByText('Easy Access Saver terms, version 3.2')).toBeInTheDocument();
    const button = await screen.findByRole('button', { name: 'Open my account' });
    expect(button).toHaveAttribute('aria-disabled', 'true');
    await userEvent.click(button);
    expect(calls.some((c) => c.operationName === 'RequestAccountOpening')).toBe(false);
  });

  it('shows the close match wording and does not link', async () => {
    page({
      allowed: false,
      payees: [],
      account: null,
      payeeAnswer: () => ({ data: { submitPayee: { __typename: 'SubmitPayeePayload', linked: false, payee: payee('CLOSE_MATCH', false) } } }),
    });
    await screen.findByText('Easy Access Saver terms, version 3.2');
    await userEvent.type(await screen.findByLabelText('Sort code'), '00-00-01');
    await userEvent.type(screen.getByLabelText('Account number'), '12345678');
    await userEvent.type(screen.getByLabelText('First deposit (GBP)'), '500.00');
    await userEvent.click(screen.getByRole('button', { name: 'Check the name' }));
    expect(await screen.findByText('Name check result: close match.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Check the name again' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Open my account' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('shows an error for NO_MATCH and a retry message when the gateway is unavailable', async () => {
    let n = 0;
    page({
      allowed: false,
      payees: [],
      account: null,
      payeeAnswer: () => {
        n += 1;
        return n === 1 ? { data: { submitPayee: { __typename: 'SubmitPayeePayload', linked: false, payee: payee('NO_MATCH', false) } } } : new Error('503');
      },
    });
    await screen.findByText('Easy Access Saver terms, version 3.2');
    await userEvent.type(await screen.findByLabelText('Sort code'), '000001');
    await userEvent.type(screen.getByLabelText('Account number'), '12345678');
    await userEvent.type(screen.getByLabelText('First deposit (GBP)'), '5');
    await userEvent.click(screen.getByRole('button', { name: 'Check the name' }));
    expect(await screen.findByText('Name check result: no match.')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Check the name again' }));
    expect(await screen.findByText('We could not complete the name check.')).toBeInTheDocument();
  });

  it('lists failing gates from a 409 and opens when allowed', async () => {
    page({
      allowed: true,
      payees: [payee('MATCH', true)],
      account: null,
      open: () => ({ data: { requestAccountOpening: { __typename: 'RequestAccountOpeningPayload', failingGates: ['COP_RECORDED_WHERE_LINKED'], receipt: null } } }),
    });
    const button = await screen.findByRole('button', { name: 'Open my account' });
    await waitFor(() => expect(button).toHaveAttribute('aria-disabled', 'false'));
    await userEvent.click(button);
    const list = await screen.findByRole('list', { name: 'Checks not passed' });
    expect(list).toHaveTextContent('Funding account name check');
  });

  it('shows the masked identifiers once the account exists', async () => {
    page({
      allowed: true,
      payees: [payee('MATCH', true)],
      account: { __typename: 'Account', id: 'ac', accountStatus: 'OPEN', openedAt: '2025-12-13T10:00:00Z', identifiers: [
        { __typename: 'AccountIdentifier', id: 'i1', identifierType: 'SORT_CODE', maskedValue: '**-**-00', identifierStatus: 'ISSUED' },
        { __typename: 'AccountIdentifier', id: 'i2', identifierType: 'ACCOUNT_NUMBER', maskedValue: '****5678', identifierStatus: 'ISSUED' },
      ] },
    });
    expect(await screen.findByText('Your Easy Access Saver is open.')).toBeInTheDocument();
    expect(screen.getByText('**-**-00')).toBeInTheDocument();
    expect(screen.getByText('****5678')).toBeInTheDocument();
    expect(screen.getByText('Account opened')).toBeInTheDocument();
  });
});
