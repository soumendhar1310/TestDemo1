import { useApolloClient } from '@apollo/client';
import { createContext, useCallback, useContext, useEffect, useMemo, useState, useSyncExternalStore, type ReactNode } from 'react';
import { LoginDocument, LogoutDocument, MeDocument } from '../graphql/auth';
import { clearSession, getSession, setSession, subscribeSession, type Principal, type Role } from './session';

export interface AuthState {
  isAuthenticated: boolean;
  user: Principal | null;
  role: Role | null;
  login: (loginName: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

function toRole(principal: Principal | null): Role | null {
  if (!principal) return null;
  return principal.principalType === 'ANALYST' ? 'ANALYST' : 'APPLICANT';
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const client = useApolloClient();
  const session = useSyncExternalStore(subscribeSession, getSession, getSession);
  // A restored session is confirmed with `me`; a revoked token clears itself through the error link.
  const [, setChecked] = useState(false);

  useEffect(() => {
    if (!getSession()) {
      setChecked(true);
      return;
    }
    let cancelled = false;
    client
      .query({ query: MeDocument, fetchPolicy: 'network-only' })
      .catch(() => undefined)
      .finally(() => {
        if (!cancelled) setChecked(true);
      });
    return () => {
      cancelled = true;
    };
  }, [client]);

  const login = useCallback(
    async (loginName: string, password: string) => {
      const result = await client.mutate({ mutation: LoginDocument, variables: { input: { loginName, password } } });
      const payload = result.data?.login;
      if (!payload) throw new Error('Sign-in failed');
      await client.clearStore();
      setSession({ token: payload.token, expiresAt: payload.expiresAt, principal: payload.principal });
    },
    [client],
  );

  const logout = useCallback(async () => {
    try {
      await client.mutate({ mutation: LogoutDocument });
    } catch {
      /* the session is dropped locally even if the server already forgot it */
    } finally {
      clearSession();
      await client.clearStore();
    }
  }, [client]);

  const value = useMemo<AuthState>(() => {
    const user = session?.principal ?? null;
    return { isAuthenticated: session !== null, user, role: toRole(user), login, logout };
  }, [session, login, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
