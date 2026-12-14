import { Alert, Button, Card } from '../ui';

/** Wireframe 03 section C. The result is never guessed: only the backend's state and verification are shown. */
export function PhoneCheckSection({
  state,
  result,
  busy,
  error,
  onStart,
  onRefresh,
}: {
  state: string;
  result: string | null;
  busy: boolean;
  error?: string | null;
  onStart: () => void;
  onRefresh: () => void;
}) {
  const pending = state === 'IDENTITY_PENDING';
  const canStart = state === 'DETAILS_CAPTURED' || (pending && result === 'UNAVAILABLE');
  return (
    <Card selected aria-labelledby="dig-h">
      <h2 id="dig-h">C. Check your identity with your phone</h2>
      <p>We use a trusted identity service to check your photo ID and confirm it matches you. It usually takes a few minutes.</p>
      {error && (
        <Alert tone="err" role="alert">
          <p>
            <strong>Error: {error}</strong>
          </p>
        </Alert>
      )}
      {pending && (
        <Alert tone="warn">
          <div>
            <p>
              <strong>Your identity check is still in progress.</strong>
            </p>
            <p>
              Your application stays at <strong>Identity pending</strong> until we have a result. You can close this page and come back. We will keep your place.
            </p>
          </div>
        </Alert>
      )}
      <div className="flex flex-wrap items-center gap-4">
        <Button type="button" onClick={onStart} disabled={busy || !canStart}>
          Start identity check
        </Button>
        <Button type="button" variant="secondary" onClick={onRefresh}>
          Check progress
        </Button>
      </div>
    </Card>
  );
}
