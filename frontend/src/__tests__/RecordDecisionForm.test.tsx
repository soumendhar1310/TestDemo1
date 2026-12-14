import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { RecordDecisionForm } from '../components/referrals/RecordDecisionForm';
import { renderApp, type Responder } from '../test/render';

function form(opts: { marker?: boolean; responder?: Responder; onDecided?: () => void } = {}) {
  return renderApp(
    <RecordDecisionForm caseId="c1" caseVersion={3} marker={opts.marker ? { id: 'm1' } : null} existingReviewId={null} basicAccountEligible onDecided={opts.onDecided ?? vi.fn()} onCancel={vi.fn()} />,
    { responder: opts.responder },
  );
}

const decided = {
  data: {
    decideReferral: {
      __typename: 'DecideReferralPayload',
      decision: { __typename: 'Decision', id: 'd', outcome: 'DECLINED' },
      case: { __typename: 'ReferralCase', id: 'c1', caseStatus: 'DECIDED', version: 4 },
      application: { __typename: 'Application', id: 'a', lifecycleState: 'DECLINED' },
    },
  },
};

describe('RecordDecisionForm', () => {
  it('requires a plain reason to decline', async () => {
    const { calls } = form();
    await userEvent.click(screen.getByLabelText('Decline'));
    await userEvent.click(screen.getByRole('button', { name: 'Record decision' }));
    expect(await screen.findByText('Error: a decline needs at least one reason in plain words.')).toBeInTheDocument();
    expect(calls.some((c) => c.operationName === 'DecideReferral')).toBe(false);
  });

  it('rejects markup in the reason', async () => {
    form();
    await userEvent.click(screen.getByLabelText('Decline'));
    await userEvent.type(screen.getByLabelText('Reason shown to the applicant'), '<b>no</b>');
    await userEvent.click(screen.getByRole('button', { name: 'Record decision' }));
    expect(await screen.findByText(/a decline needs at least one reason/)).toBeInTheDocument();
  });

  it('needs the support need review before a decline, then records it and sends the decision', async () => {
    const { calls } = form({
      marker: true,
      responder: (op) =>
        op.operationName === 'RecordVulnerabilityReview'
          ? { data: { recordVulnerabilityReview: { __typename: 'RecordVulnerabilityReviewPayload', review: { __typename: 'VulnerabilityReview', id: 'rv1', vulnerabilityMarkerId: 'm1', reviewOutcome: 'NO_BARRIER_TO_DECISION' } } } }
          : decided,
    });
    await userEvent.click(screen.getByLabelText('Decline'));
    expect(screen.getByText('This applicant has a consented support need. Confirm you have reviewed it before declining.')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('Reason shown to the applicant'), 'We could not confirm your address.');
    await userEvent.click(screen.getByRole('button', { name: 'Record decision' }));
    expect(await screen.findByText(/Confirm you have reviewed the consented support need before declining/)).toBeInTheDocument();
    expect(calls.some((c) => c.operationName === 'DecideReferral')).toBe(false);

    await userEvent.click(screen.getByLabelText('I have reviewed the consented support need'));
    await waitFor(() => expect(screen.getByLabelText('I have reviewed the consented support need')).toBeChecked());
    await userEvent.click(screen.getByRole('button', { name: 'Record decision' }));
    await waitFor(() => expect(calls.some((c) => c.operationName === 'DecideReferral')).toBe(true));
    const input = calls.find((c) => c.operationName === 'DecideReferral')?.variables.input as Record<string, unknown>;
    expect(input).toMatchObject({ caseId: 'c1', outcome: 'DECLINED', caseVersion: 3, vulnerabilityReviewId: 'rv1' });
    expect(typeof input.idempotencyKey).toBe('string');
  });
});
