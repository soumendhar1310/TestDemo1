import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { StatusPage } from '../pages/StatusPage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp, type Responder } from '../test/render';

function status(state: string, extra: Record<string, unknown> = {}) {
  return {
    __typename: 'ApplicationStatus',
    applicationId: 'app-9',
    applicationReference: 'APP-48213',
    lifecycleState: state,
    statusLabel: 'x',
    identityProgress: 'COMPLETED',
    checksProgress: 'COMPLETED',
    referralOpen: false,
    replyBy: null,
    checksDelayed: false,
    lastUpdatedAt: '2025-12-13T10:42:00Z',
    ...extra,
  };
}

const OVERVIEW = {
  application: { __typename: 'Application', id: 'app-9', applicationReference: 'APP-48213', startedAt: '2025-12-09T09:00:00Z', lifecycleState: 'DECLINED', product: { __typename: 'Product', id: 'p1', displayName: 'Everyday Current Account' } },
  applicationDetails: { __typename: 'ApplicationDetails', applicationId: 'app-9', supportNeeds: [] },
};

function decisions(reasons: string[], offered = true) {
  return {
    decisions: {
      __typename: 'DecisionPage',
      items: [
        {
          __typename: 'Decision',
          id: 'd1',
          outcome: 'DECLINED',
          decidedAt: '2025-12-13T10:00:00Z',
          basicAccountOffered: offered,
          declineReasons: reasons.map((t, i) => ({ __typename: 'DeclineReason', id: `r${i}`, reasonText: t, displayOrder: i })),
          basicAccountOffer: offered ? { __typename: 'BasicAccountOffer', id: 'o1', basicProductId: 'basic-1', offerStatus: 'OFFERED' } : null,
        },
      ],
    },
  };
}

function open(state: string, responder: Partial<Record<string, Responder>> = {}, extra: Record<string, unknown> = {}) {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: PRINCIPAL });
  return renderApp(
    <Routes>
      <Route path="/apply/:id/status" element={<StatusPage />} />
      <Route path="/apply/:id/details" element={<h1>Details page</h1>} />
    </Routes>,
    {
      route: '/apply/app-9/status',
      responder: (op) => {
        const custom = responder[op.operationName];
        if (custom) return custom(op);
        if (op.operationName === 'ApplicationStatus') return { data: { applicationStatus: status(state, extra) } };
        if (op.operationName === 'StatusOverview') return { data: OVERVIEW };
        return { data: {} };
      },
    },
  );
}

describe('StatusPage decision states', () => {
  it('renders decline reasons as plain text and never as markup', async () => {
    const hostile = '<img src=x onerror=alert(1)> We could not match your address.';
    const { container } = open('DECLINED', { Decisions: () => ({ data: decisions([hostile, 'We were not able to confirm the source of the money.']) }) });
    expect(await screen.findByText(hostile)).toBeInTheDocument();
    expect(container.querySelector('img')).toBeNull();
    expect(screen.getByText('We were not able to confirm the source of the money.')).toBeInTheDocument();
    expect(screen.getByText(/We cannot open an Everyday Current Account for you at this time/)).toBeInTheDocument();
    expect(screen.getByText(/never based on a support need/)).toBeInTheDocument();
  });

  it('offers a Basic Bank Account and starts an application for it', async () => {
    const { calls } = open('DECLINED', {
      Decisions: () => ({ data: decisions(['A reason.']) }),
      StartApplication: () => ({
        data: { startApplication: { __typename: 'StartApplicationPayload', restored: false, resumptionToken: 'r', application: { __typename: 'Application', id: 'app-10', applicationReference: 'APP-2', productId: 'basic-1', lifecycleState: 'STARTED', version: 0 }, session: null } },
      }),
    });
    await userEvent.click(await screen.findByRole('button', { name: 'Choose Basic Bank Account' }));
    expect(await screen.findByRole('heading', { name: 'Details page' })).toBeInTheDocument();
    const start = calls.find((c) => c.operationName === 'StartApplication');
    expect((start?.variables.input as { productId: string }).productId).toBe('basic-1');
  });

  it('hides the offer on "No thanks" and shows none without an offer', async () => {
    open('DECLINED', { Decisions: () => ({ data: decisions(['A reason.']) }) });
    await userEvent.click(await screen.findByText('No thanks'));
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Choose Basic Bank Account' })).toBeNull());
  });

  it('shows no offer when the backend made none', async () => {
    open('DECLINED', { Decisions: () => ({ data: decisions(['A reason.'], false) }) });
    await screen.findByText('A reason.');
    expect(screen.queryByRole('button', { name: 'Choose Basic Bank Account' })).toBeNull();
  });

  it('shows manual review with the reply-by date and the outcomes card', async () => {
    open('MANUAL_REVIEW', {}, { referralOpen: true, replyBy: '2025-12-20T00:00:00Z' });
    expect(await screen.findByText('Status: Manual review')).toBeInTheDocument();
    expect(screen.getAllByText('20 December')).toHaveLength(2);
    expect(screen.getByRole('button', { name: 'Refresh status' })).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'All possible outcomes' })).toBeInTheDocument();
  });

  it('links an approved application on to the terms', async () => {
    open('APPROVED');
    const link = await screen.findByRole('link', { name: /terms and opening/i });
    expect(link).toHaveAttribute('href', '/apply/app-9/terms');
  });

  it('asks the customer help agent and shows its text', async () => {
    const { calls } = open('MANUAL_REVIEW', {
      RunCustomerHelp: () => ({ data: { runAdvisoryAgent: { __typename: 'RunAdvisoryAgentPayload', run: { __typename: 'AgentRun', id: 'a1', outputText: 'Your reply date is shown in the status panel.', advisoryOnly: true } } } }),
    });
    await userEvent.click(await screen.findByText('Ask a question'));
    await userEvent.type(screen.getByLabelText('Your question'), 'When will I hear?');
    await userEvent.click(screen.getByRole('button', { name: 'Send question' }));
    expect(await screen.findByText('Your reply date is shown in the status panel.')).toBeInTheDocument();
    expect((calls.find((c) => c.operationName === 'RunCustomerHelp')?.variables.input as { agentType: string }).agentType).toBe('CUSTOMER_HELP');
  });
});
