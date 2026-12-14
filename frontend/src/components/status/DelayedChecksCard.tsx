import { Alert, Card } from '../ui';

/** Wireframe 04: shown only when the backend reports `checksDelayed`. */
export function DelayedChecksCard() {
  return (
    <Card aria-labelledby="stuck-h">
      <h2 id="stuck-h">If something is taking longer than usual</h2>
      <Alert tone="warn">
        <div>
          <p>
            <strong>One of our checks is taking longer than expected.</strong>
          </p>
          <p>Your application is safe and is still open. Nothing has been approved or opened yet. You do not need to start again. Please check back later.</p>
        </div>
      </Alert>
    </Card>
  );
}
