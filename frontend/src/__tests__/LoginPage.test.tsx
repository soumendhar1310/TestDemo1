import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { LoginPage } from '../pages/LoginPage';
import { PRINCIPAL, renderApp } from '../test/render';

const page = (
  <Routes>
    <Route path="/login" element={<LoginPage />} />
    <Route path="/" element={<p>home</p>} />
  </Routes>
);

describe('LoginPage', () => {
  it('shows the seed login hint read from the injected canonical values', () => {
    renderApp(page, { route: '/login' });
    expect(screen.getByText(/applicant@test\.local \/ Applicant-Pass1!/)).toBeInTheDocument();
  });

  it('signs in through the form and goes home', async () => {
    const { calls } = renderApp(page, {
      route: '/login',
      responder: () => ({ data: { login: { __typename: 'LoginPayload', token: 't', tokenType: 'Bearer', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: PRINCIPAL } } }),
    });
    await userEvent.type(screen.getByLabelText('Login name'), 'applicant@test.local');
    await userEvent.type(screen.getByLabelText('Password'), 'pw');
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }));
    expect(await screen.findByText('home')).toBeInTheDocument();
    expect(calls[0].variables).toEqual({ input: { loginName: 'applicant@test.local', password: 'pw' } });
  });

  it('shows an error alert for bad credentials and stays on the page', async () => {
    renderApp(page, { route: '/login', responder: () => new Error('401') });
    await userEvent.type(screen.getByLabelText('Login name'), 'x');
    await userEvent.type(screen.getByLabelText('Password'), 'y');
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }));
    await waitFor(() => expect(screen.getByRole('alert')).toBeInTheDocument());
    expect(screen.queryByText('home')).not.toBeInTheDocument();
  });
});
