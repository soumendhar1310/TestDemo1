import { act, screen, waitFor } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { StatusPage } from '../pages/StatusPage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp } from '../test/render';

function statusOf(state: string, extra: Record<string, unknown> = {}) {
  return {
    __typename: 'ApplicationStatus',
    applicationId: 'app-4',
    applicationReference: 'APP-48216',
    lifecycleState: state,
    statusLabel: 'x',
    identityProgress: 'COMPLETED',
    checksProgress: 'IN_PROGRESS',
    referralOpen: false,
    replyBy: null,
    checksDelayed: false,
    lastUpdatedAt: '2025-12-13T10:42:00Z',
    ...extra,
  };
}

const OVERVIEW = {
  application: { __typename: 'Application', id: 'app-4', applicationReference: 'APP-48216', startedAt: '2025-12-09T09:00:00Z', lifecycleState: 'SCREENING', product: { __typename: 'Product', id: 'p', displayName: 'Easy Access Saver' } },
  applicationDetails: {
    __typename: 'ApplicationDetails',
    applicationId: 'app-4',
    supportNeeds: [
      { __typename: 'VulnerabilityMarker', id: 's1', supportNeedCategory: 'LARGE_PRINT', consented: true, revokedAt: null },
      { __typename: 'VulnerabilityMarker', id: 's2', supportNeedCategory: 'NAMED_CONTACT', consented: true, revokedAt: '2025-12-10T00:00:00Z' },
    ],
  },
};

function page(states: string[], extra: Record<string, unknown> = {}, pollMs = 40) {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: PRINCIPAL });
  let n = 0;
  const result = renderApp(
    <Routes>
      <Route path="/apply/:id/status" element={<StatusPage pollMs={pollMs} />} />
    </Routes>,
    {
      route: '/apply/app-4/status',
      responder: (op) => {
        if (op.operationName === 'ApplicationStatus') {
          const state = states[Math.min(n, states.length - 1)];
          n += 1;
          return { data: { applicationStatus: statusOf(state, extra) } };
        }
        if (op.operationName === 'StatusOverview') return { data: OVERVIEW };
        if (op.operationName === 'Me') return { data: { me: PRINCIPAL } };
        return { data: {} };
      },
    },
  );
  return result;
}

const statusCalls = (calls: { operationName: string }[]) => calls.filter((c) => c.operationName === 'ApplicationStatus').length;

afterEach(() => vi.useRealTimers());

describe('StatusPage', () => {
  it('renders the in-progress view with the application card and support list', async () => {
    page(['SCREENING']);
    expect(await screen.findByRole('heading', { name: 'We are checking your application' })).toBeInTheDocument();
    expect(await screen.findByText('Easy Access Saver')).toBeInTheDocument();
    expect(screen.getByText('APP-48216')).toBeInTheDocument();
    for (const step of ['Details received', 'Identity confirmed', 'Standard checks', 'Decision']) expect(screen.getByText(step)).toBeInTheDocument();
    expect(screen.getByText('Large print:')).toBeInTheDocument();
    expect(screen.queryByText(/Named contact/)).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ask a question' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Refresh my status' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Save and exit', description: '' })).toBeInTheDocument();
  });

  it('shows the delayed-checks alert only when flagged', async () => {
    const { unmount } = page(['SCREENING']);
    await screen.findByText('Easy Access Saver');
    expect(screen.queryByText('One of our checks is taking longer than expected.')).not.toBeInTheDocument();
    unmount();
    page(['SCREENING'], { checksDelayed: true });
    expect(await screen.findByText('One of our checks is taking longer than expected.')).toBeInTheDocument();
  });

  it('keeps polling while checks run and stops on a decision state', async () => {
    const { calls } = page(['SCREENING', 'SCREENING', 'APPROVED']);
    await waitFor(() => expect(screen.getAllByText('Approved').length).toBeGreaterThan(0), { timeout: 3000 });
    const atDecision = statusCalls(calls);
    expect(atDecision).toBeGreaterThanOrEqual(3);
    await act(async () => {
      await new Promise((r) => setTimeout(r, 250));
    });
    expect(statusCalls(calls)).toBe(atDecision);
  });

  it('stops polling for a manual review and tells the applicant a person will look', async () => {
    const { calls } = page(['MANUAL_REVIEW'], { referralOpen: true, checksProgress: 'NEEDS_REVIEW' });
    expect(await screen.findByText('Status: Manual review')).toBeInTheDocument();
    const first = statusCalls(calls);
    await act(async () => {
      await new Promise((r) => setTimeout(r, 200));
    });
    expect(statusCalls(calls)).toBe(first);
  });

  it('renders no screening detail', async () => {
    const { container } = page(['MANUAL_REVIEW'], { referralOpen: true, checksProgress: 'NEEDS_REVIEW' });
    await screen.findByText('Status: Manual review');
    expect(container.textContent ?? '').not.toMatch(/sanction|PEP|politically|adverse|risk|match|rating/i);
  });
});
