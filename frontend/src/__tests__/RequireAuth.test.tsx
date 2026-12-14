import { screen } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { RequireAuth } from '../components/auth/RequireAuth';
import { setSession } from '../lib/session';
import { PRINCIPAL, renderApp } from '../test/render';

function routes() {
  return (
    <Routes>
      <Route path="/login" element={<p>login screen</p>} />
      <Route path="/" element={<p>home</p>} />
      <Route path="/secret" element={<RequireAuth><p>secret</p></RequireAuth>} />
      <Route path="/analyst" element={<RequireAuth role="ANALYST"><p>analyst area</p></RequireAuth>} />
    </Routes>
  );
}

function signIn(principalType: string) {
  setSession({ token: 't', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: { ...PRINCIPAL, principalType } });
}

describe('RequireAuth', () => {
  it('redirects anonymous visitors to /login', () => {
    renderApp(routes(), { route: '/secret' });
    expect(screen.getByText('login screen')).toBeInTheDocument();
  });

  it('renders children when signed in', () => {
    signIn('APPLICANT');
    renderApp(routes(), { route: '/secret' });
    expect(screen.getByText('secret')).toBeInTheDocument();
  });

  it('sends an applicant away from an analyst route', () => {
    signIn('APPLICANT');
    renderApp(routes(), { route: '/analyst' });
    expect(screen.getByText('home')).toBeInTheDocument();
  });

  it('lets an analyst into an analyst route', () => {
    signIn('ANALYST');
    renderApp(routes(), { route: '/analyst' });
    expect(screen.getByText('analyst area')).toBeInTheDocument();
  });
});
