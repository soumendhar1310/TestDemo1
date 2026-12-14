import { Badge, Card } from '../ui';
import { statusBadge } from './status';

export function ApplicationSummaryCard({ accountName, reference, state, hint }: { accountName: string; reference: string; state: string; hint?: string }) {
  const badge = statusBadge(state);
  return (
    <Card aria-labelledby="sum-h">
      <h2 id="sum-h" className="text-[22px]">
        Your application
      </h2>
      <dl className="m-0 grid grid-cols-[110px_1fr] gap-x-4 gap-y-2">
        <dt className="font-bold text-muted">Account</dt>
        <dd className="m-0">{accountName}</dd>
        <dt className="font-bold text-muted">Reference</dt>
        <dd className="m-0">{reference}</dd>
        <dt className="font-bold text-muted">Status</dt>
        <dd className="m-0">
          <Badge tone={badge.tone}>{badge.label}</Badge>
        </dd>
      </dl>
      {hint && <p className="hint mt-3">{hint}</p>}
    </Card>
  );
}
