import { act, renderHook, waitFor } from '@testing-library/react';
import { ApolloProvider } from '@apollo/client';
import type { ReactNode } from 'react';
import { describe, expect, it } from 'vitest';
import { useAuth, AuthProvider } from '../lib/auth-context';
import { getToken } from '../lib/session';
import { PRINCIPAL, mockClient } from '../test/render';

function setup() {
  const { client, calls } = mockClient((op) => {
    if (op.operationName === 'Login')
      return { data: { login: { __typename: 'LoginPayload', token: 'tok-1', tokenType: 'Bearer', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: PRINCIPAL } } };
    if (op.operationName === 'Logout') return { data: { logout: { __typename: 'LogoutPayload', success: true } } };
    return { data: { me: PRINCIPAL } };
  });
  const wrapper = ({ children }: { children: ReactNode }) => (
    <ApolloProvider client={client}>
      <AuthProvider>{children}</AuthProvider>
    </ApolloProvider>
  );
  return { ...renderHook(() => useAuth(), { wrapper }), calls, client };
}

describe('AuthProvider', () => {
  it('starts signed out', () => {
    const { result } = setup();
    expect(result.current.isAuthenticated).toBe(false);
    expect(result.current.role).toBeNull();
  });

  it('login stores the token in memory and sessionStorage and exposes the user and role', async () => {
    const { result } = setup();
    await act(() => result.current.login('applicant@test.local', 'pw'));
    await waitFor(() => expect(result.current.isAuthenticated).toBe(true));
    expect(getToken()).toBe('tok-1');
    expect(sessionStorage.getItem('onboarding.auth.token')).toContain('tok-1');
    expect(result.current.user?.displayName).toBe('Test Applicant');
    expect(result.current.role).toBe('APPLICANT');
  });

  it('logout calls the mutation, clears the session and the cache', async () => {
    const { result, calls, client } = setup();
    await act(() => result.current.login('a', 'b'));
    await act(() => result.current.logout());
    expect(calls.some((c) => c.operationName === 'Logout')).toBe(true);
    expect(result.current.isAuthenticated).toBe(false);
    expect(getToken()).toBeNull();
    expect(sessionStorage.getItem('onboarding.auth.token')).toBeNull();
    expect(client.cache.extract()).toEqual({});
  });
});
