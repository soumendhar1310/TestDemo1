import { screen, within } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { ReferralQueuePage } from '../pages/ReferralQueuePage';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp } from '../test/render';

const soon = new Date(Date.now() + 24 * 3600 * 1000).toISOString();
const later = new Date(Date.now() + 10 * 24 * 3600 * 1000).toISOString();

function row(id: string, ref: string, trigger: string, status: string, target: string, analyst: string | null) {
  return { __typename: 'ReferralCase', id, caseReference: ref, trigger, caseStatus: status, decisionTargetAt: target, currentAnalystId: analyst, application: { __typename: 'Application', id: `a-${id}`, applicationReference: `APP-${id}` } };
}

describe('ReferralQueuePage', () => {
  it('lists open cases in the order given with links, markers and the count hint', async () => {
    setSession({ token: 't', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), principal: { ...PRINCIPAL, principalType: 'ANALYST', roles: ['ANALYST'], analystId: 'an1' } });
    renderApp(
      <Routes>
        <Route path="/analyst/queue" element={<ReferralQueuePage />} />
      </Routes>,
      {
        route: '/analyst/queue',
        responder: () => ({
          data: {
            referralQueue: {
              __typename: 'ReferralCasePage',
              totalCount: 3,
              items: [row('1', 'RC-1042', 'PEP', 'UNDER_REVIEW', soon, 'other'), row('2', 'RC-1051', 'FAILED_IDENTITY', 'ASSIGNED', later, 'an1'), row('3', 'RC-1057', 'HIGH_RISK', 'OPEN', later, null)],
            },
          },
        }),
      },
    );
    const table = await screen.findByRole('table', { name: 'Open referral cases' });
    const rows = within(table).getAllByRole('row').slice(1);
    expect(rows.map((r) => within(r).getAllByRole('cell')[0].textContent)).toEqual(['RC-1042', 'RC-1051', 'RC-1057']);
    expect(within(rows[0]).getByText(/due soon/)).toBeInTheDocument();
    expect(within(rows[1]).queryByText(/due soon/)).toBeNull();
    expect(within(rows[1]).getByText('You')).toBeInTheDocument();
    expect(within(rows[2]).getByText('Unassigned')).toBeInTheDocument();
    expect(within(rows[0]).getByRole('link', { name: 'RC-1042' })).toHaveAttribute('href', '/analyst/cases/1');
    expect(screen.getByText('Showing 3 of 3 open cases. Page 1 of 1.')).toBeInTheDocument();
  });
});
