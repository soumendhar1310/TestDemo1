import { ApolloError } from '@apollo/client';

/** The backend's own error code (for example DOCUMENT_EXPIRED), when the BFF passed it through. */
export function backendCodeOf(error: unknown): string | undefined {
  if (!(error instanceof ApolloError)) return undefined;
  const ext = error.graphQLErrors[0]?.extensions;
  return ext && typeof ext.backendCode === 'string' ? ext.backendCode : undefined;
}

export const EXPIRED_MESSAGE = 'this document has expired. Enter a valid date or choose another document.';
export const EXPIRY_FORMAT_MESSAGE = 'enter the expiry date, for example 31 07 2031';

/** "31 07 2031" -> "2031-07-31"; "07 2031" -> last day of that month. Null when it does not parse. */
export function parseExpiry(text: string): string | null {
  const full = /^\s*(\d{1,2})[\s/.-]+(\d{1,2})[\s/.-]+(\d{4})\s*$/.exec(text);
  const part = /^\s*(\d{1,2})[\s/.-]+(\d{4})\s*$/.exec(text);
  let y: number;
  let mo: number;
  let d: number;
  if (full) {
    [d, mo, y] = [Number(full[1]), Number(full[2]), Number(full[3])];
  } else if (part) {
    mo = Number(part[1]);
    y = Number(part[2]);
    d = new Date(Date.UTC(y, mo, 0)).getUTCDate();
  } else return null;
  const date = new Date(Date.UTC(y, mo - 1, d));
  if (date.getUTCFullYear() !== y || date.getUTCMonth() !== mo - 1 || date.getUTCDate() !== d) return null;
  return `${y}-${String(mo).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
}
