import { Link } from 'react-router-dom';
import { Badge, type Tone } from '../ui';

export interface QueueRow {
  id: string;
  caseReference: string;
  trigger: string;
  caseStatus: string;
  decisionTargetAt: string;
  currentAnalystId?: string | null;
}

export const TRIGGER_LABEL: Record<string, string> = {
  FAILED_IDENTITY: 'Failed identity check',
  PEP: 'Politically exposed person match',
  HIGH_RISK: 'High risk rating',
  VULNERABILITY_REVIEW: 'Consented vulnerability, decline considered',
};

export const CASE_STATUS: Record<string, { label: string; tone: Tone }> = {
  OPEN: { label: 'Open', tone: 'neutral' },
  ASSIGNED: { label: 'Manual review', tone: 'warn' },
  UNDER_REVIEW: { label: 'Manual review', tone: 'warn' },
  DECIDED: { label: 'Decided', tone: 'ok' },
  CLOSED: { label: 'Closed', tone: 'neutral' },
};

const DUE_SOON_MS = 3 * 24 * 3600 * 1000;

export function formatTarget(iso: string): string {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('en-GB', { day: 'numeric', month: 'long' });
}

export function isDueSoon(iso: string, now = Date.now()): boolean {
  const t = Date.parse(iso);
  return !Number.isNaN(t) && t - now <= DUE_SOON_MS;
}

/** Wireframe 05 Part B "Open referral cases". Rows arrive ordered by target date from the backend. */
export function ReferralQueueTable({ rows, analystId }: { rows: QueueRow[]; analystId: string | null | undefined }) {
  return (
    <table className="w-full border-collapse bg-white">
      <caption className="pb-2.5 text-left text-lg font-bold">Open referral cases</caption>
      <thead>
        <tr>
          {['Case', 'Reason for referral', 'Decision target date', 'Status', 'Assigned to'].map((h) => (
            <th key={h} scope="col" className="bg-neutral-soft p-3 text-left text-[15px]">
              {h}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {rows.map((r) => {
          const badge = CASE_STATUS[r.caseStatus] ?? { label: r.caseStatus, tone: 'neutral' as Tone };
          const assigned = !r.currentAnalystId ? 'Unassigned' : r.currentAnalystId === analystId ? 'You' : 'Another analyst';
          return (
            <tr key={r.id}>
              <td className="border-b border-line p-3 align-top">
                <Link className="link" to={`/analyst/cases/${r.id}`}>
                  {r.caseReference}
                </Link>
              </td>
              <td className="border-b border-line p-3 align-top">{TRIGGER_LABEL[r.trigger] ?? r.trigger}</td>
              <td className="border-b border-line p-3 align-top">
                {formatTarget(r.decisionTargetAt)}
                {isDueSoon(r.decisionTargetAt) ? ' (due soon)' : ''}
              </td>
              <td className="border-b border-line p-3 align-top">
                <Badge tone={badge.tone}>{badge.label}</Badge>
              </td>
              <td className="border-b border-line p-3 align-top">{assigned}</td>
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}
