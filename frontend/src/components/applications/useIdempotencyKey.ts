import { useCallback, useRef } from 'react';

/**
 * One idempotency key per user intent, held in a ref so a retry after a network failure reuses it.
 * The key changes when the scope (what is being sent) changes, and after the server has answered.
 */
export function useIdempotencyKey(): { keyFor: (scope: string) => string; rotate: () => void } {
  const ref = useRef<{ scope: string; key: string } | null>(null);
  const keyFor = useCallback((scope: string) => {
    if (!ref.current || ref.current.scope !== scope) ref.current = { scope, key: globalThis.crypto.randomUUID() };
    return ref.current.key;
  }, []);
  const rotate = useCallback(() => {
    ref.current = null;
  }, []);
  return { keyFor, rotate };
}
