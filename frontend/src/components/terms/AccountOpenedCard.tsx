import { Alert, Badge, Card } from '../ui';

/** Wireframe 06 final state. Only the masked identifiers the backend returns are shown. */
export function AccountOpenedCard({ productName, accountName, sortCode, accountNumber }: { productName: string; accountName: string; sortCode: string; accountNumber: string }) {
  return (
    <Card tint aria-labelledby="done-h">
      <h2 id="done-h">Your account is open</h2>
      <Alert tone="ok">
        <p>
          <strong>Your {productName} is open.</strong>
        </p>
      </Alert>
      <dl className="m-0 grid grid-cols-[210px_1fr] gap-x-4 gap-y-2">
        <dt className="font-bold text-muted">Account name</dt>
        <dd className="m-0">{accountName}</dd>
        <dt className="font-bold text-muted">Sort code</dt>
        <dd className="m-0">{sortCode}</dd>
        <dt className="font-bold text-muted">Account number</dt>
        <dd className="m-0">{accountNumber}</dd>
        <dt className="font-bold text-muted">Status</dt>
        <dd className="m-0">
          <Badge tone="ok">Account opened</Badge>
        </dd>
      </dl>
    </Card>
  );
}
