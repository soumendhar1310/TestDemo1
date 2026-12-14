import { Alert, Card } from '../ui';

/** Wireframe 03 right column: "What can happen next". The failure alert shows only after a failed check. */
export function IdentityOutcomesCard({ failed, replyBy }: { failed: boolean; replyBy?: string | null }) {
  const date = replyBy ? new Date(replyBy).toLocaleDateString('en-GB', { day: 'numeric', month: 'long' }) : null;
  return (
    <Card aria-labelledby="out-h">
      <h2 id="out-h" className="text-[22px]">
        What can happen next
      </h2>
      <Alert tone="ok">
        <p>
          <strong>Verified.</strong> We record the result and the time, then carry on with your application checks.
        </p>
      </Alert>
      {failed && (
        <Alert tone="err" role="alert">
          <div>
            <p>
              <strong>We could not confirm your identity.</strong>
            </p>
            <p>
              This does not mean you have been turned down. A member of our team will look at your application and contact you by {date ? `your target date, ${date}` : 'your target date'}. Your application is not opened until that review is done.
            </p>
          </div>
        </Alert>
      )}
    </Card>
  );
}
