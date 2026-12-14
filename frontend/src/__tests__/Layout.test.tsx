import { screen, within } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { Layout } from '../components/layout/Layout';
import { stepForPath } from '../components/layout/ProgressSteps';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp } from '../test/render';

const app = (
  <Routes>
    <Route element={<Layout />}>
      <Route path="/" element={<h1>Page</h1>} />
      <Route path="/apply/:id/details" element={<h1>Details</h1>} />
      <Route path="/apply/:id/status" element={<h1>Status</h1>} />
      <Route path="/login" element={<h1>Login</h1>} />
    </Route>
  </Routes>
);

describe('Layout shell', () => {
  it('renders utility bar, header, footer and a main landmark', () => {
    renderApp(app, { route: '/' });
    expect(screen.getByRole('link', { name: 'Skip to main content' })).toHaveAttribute('href', '#main');
    expect(screen.getByText('Your progress is saved automatically')).toBeInTheDocument();
    expect(within(screen.getByRole('banner')).getByText('Digital Account Opening')).toBeInTheDocument();
    const help = screen.getByRole('navigation', { name: 'Help and support' });
    expect(within(help).getByRole('link', { name: 'Large print, extra time or a named contact' })).toBeInTheDocument();
    expect(within(help).getByRole('link', { name: 'Help' })).toBeInTheDocument();
    expect(within(help).getByRole('link', { name: 'Save and exit' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Privacy notice' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Accessibility statement' })).toBeInTheDocument();
    expect(screen.getByRole('main')).toHaveAttribute('id', 'main');
  });

  it('derives the progress step from the route', () => {
    renderApp(app, { route: '/apply/x/details' });
    const nav = screen.getByRole('navigation', { name: 'Application progress' });
    expect(within(nav).getByText('Step 2 of 6: Your details')).toBeInTheDocument();
    const items = within(nav).getAllByRole('listitem');
    expect(items).toHaveLength(6);
    expect(within(items[0]).getByText('Done')).toBeInTheDocument();
    expect(items[1]).toHaveAttribute('aria-current', 'step');
    expect(within(items[1]).getByText('Current step')).toBeInTheDocument();
    expect(within(items[2]).getByText('Not started')).toBeInTheDocument();
  });

  it('labels step 4 as In progress and hides progress on /login', () => {
    const { unmount } = renderApp(app, { route: '/apply/x/status' });
    expect(screen.getByText('In progress')).toBeInTheDocument();
    unmount();
    renderApp(app, { route: '/login' });
    expect(screen.queryByRole('navigation', { name: 'Application progress' })).not.toBeInTheDocument();
  });

  it('shows who is signed in', () => {
    setSession({ token: 't', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: PRINCIPAL });
    renderApp(app, { route: '/' });
    expect(screen.getByTestId('signed-in-as')).toHaveTextContent('Test Applicant');
    expect(screen.getByRole('button', { name: 'Sign out' })).toBeInTheDocument();
  });

  it('shows a main navigation: every signed-in user sees both sections', () => {
    setSession({ token: 't', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: PRINCIPAL });
    const { unmount } = renderApp(app, { route: '/' });
    let nav = screen.getByRole('navigation', { name: 'Main' });
    expect(within(nav).getByRole('link', { name: 'Apply for an account' })).toHaveAttribute('href', '/apply');
    expect(within(nav).getByRole('link', { name: 'Referral queue' })).toHaveAttribute('href', '/analyst');
    unmount();
    setSession({ token: 't', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: { ...PRINCIPAL, principalType: 'ANALYST' } });
    renderApp(app, { route: '/' });
    nav = screen.getByRole('navigation', { name: 'Main' });
    expect(within(nav).getByRole('link', { name: 'Referral queue' })).toHaveAttribute('href', '/analyst');
  });

  it('maps routes to steps', () => {
    expect(stepForPath('/')).toBe(1);
    expect(stepForPath('/apply/1/terms')).toBe(6);
    expect(stepForPath('/analyst/queue')).toBeNull();
  });
});
