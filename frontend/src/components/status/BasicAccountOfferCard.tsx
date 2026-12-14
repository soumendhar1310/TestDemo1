import { Button, Card, TextLink } from '../ui';

/** The Basic Bank Account offer inside the declined card. "Choose" starts an application for that product. */
export function BasicAccountOfferCard({ onChoose, onDecline, busy, error }: { onChoose: () => void; onDecline: () => void; busy: boolean; error?: string }) {
  return (
    <Card tint className="mt-4" aria-labelledby="basic-h">
      <h3 id="basic-h">You may be able to have a Basic Bank Account</h3>
      <p>You appear to qualify for a Basic Bank Account. It lets you receive money, pay bills by direct debit and withdraw cash. It has no overdraft.</p>
      {error && (
        <p className="error-text" role="alert">
          {error}
        </p>
      )}
      <div className="flex flex-wrap items-center gap-4">
        <Button type="button" onClick={onChoose} disabled={busy}>
          Choose Basic Bank Account
        </Button>
        <TextLink
          href="#other"
          onClick={(e) => {
            e.preventDefault();
            onDecline();
          }}
        >
          No thanks
        </TextLink>
      </div>
    </Card>
  );
}
