import type { LoginMutation } from '../graphql/__generated__/graphql';

export type Principal = LoginMutation['login']['principal'];
export type Role = 'APPLICANT' | 'ANALYST';

export interface Session {
  token: string;
  expiresAt: string;
  principal: Principal;
}

/** One key, shared with the repository's shared_config.json. */
export const SESSION_STORAGE_KEY = 'onboarding.auth.token';

let current: Session | null = null;
const listeners = new Set<() => void>();

function isSession(value: unknown): value is Session {
  if (typeof value !== 'object' || value === null) return false;
  const v = value as Record<string, unknown>;
  return typeof v.token === 'string' && typeof v.expiresAt === 'string' && typeof v.principal === 'object' && v.principal !== null;
}

function load(): Session | null {
  try {
    const raw = sessionStorage.getItem(SESSION_STORAGE_KEY);
    if (!raw) return null;
    const parsed: unknown = JSON.parse(raw);
    if (!isSession(parsed) || Date.parse(parsed.expiresAt) <= Date.now()) {
      sessionStorage.removeItem(SESSION_STORAGE_KEY);
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

current = load();

/** Token in memory, mirrored to sessionStorage so a reload keeps the session. */
export function getSession(): Session | null {
  return current;
}

export function getToken(): string | null {
  return current?.token ?? null;
}

export function setSession(session: Session): void {
  current = session;
  try {
    sessionStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
  } catch {
    /* storage unavailable: the in-memory copy still works for this page load */
  }
  listeners.forEach((l) => l());
}

export function clearSession(): void {
  current = null;
  try {
    sessionStorage.removeItem(SESSION_STORAGE_KEY);
  } catch {
    /* ignore */
  }
  listeners.forEach((l) => l());
}

export function subscribeSession(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/** Test helper: forget the in-memory copy and re-read storage. */
export function reloadSessionFromStorage(): void {
  current = load();
}
