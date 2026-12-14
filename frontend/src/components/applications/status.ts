import type { Tone } from '../ui';

const LABELS: Record<string, { label: string; tone: Tone }> = {
  STARTED: { label: 'Started', tone: 'neutral' },
  DETAILS_CAPTURED: { label: 'Details captured', tone: 'ok' },
  IDENTITY_PENDING: { label: 'Identity pending', tone: 'info' },
  SCREENING: { label: 'Checks in progress', tone: 'info' },
  MANUAL_REVIEW: { label: 'Being reviewed', tone: 'warn' },
  APPROVED: { label: 'Approved', tone: 'ok' },
  ACCOUNT_OPENED: { label: 'Account opened', tone: 'ok' },
  DECLINED: { label: 'Declined', tone: 'err' },
  ABANDONED: { label: 'Abandoned', tone: 'neutral' },
};

export const TERMINAL_STATES = new Set(['DECLINED', 'ABANDONED', 'ACCOUNT_OPENED']);

export function statusBadge(state: string): { label: string; tone: Tone } {
  return LABELS[state] ?? { label: state, tone: 'neutral' };
}
