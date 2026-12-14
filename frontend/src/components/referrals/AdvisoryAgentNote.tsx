import { Alert } from '../ui';

function formatGenerated(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  return `${d.toLocaleDateString('en-GB', { day: 'numeric', month: 'long' })}, ${d.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })}`;
}

/** The Referral summary agent's text, as plain text. It carries no decision control. */
export function AdvisoryAgentNote({ text, citedSource, generatedAt, failed }: { text?: string; citedSource?: string | null; generatedAt?: string; failed?: boolean }) {
  return (
    <div className="mt-5">
      <Alert tone="info">
        <p>
          <strong>Summary suggestion from the Referral summary agent (advice only)</strong>
        </p>
        <p>
          {failed ? 'No summary is available right now. You can still make the decision.' : (text ?? 'Preparing a summary…')}
          {!failed && citedSource ? ` Source: ${citedSource}.` : ''}
          {!failed && generatedAt ? ` Generated ${formatGenerated(generatedAt)}.` : ''} The agent cannot approve, decline, change a risk rating or open an account. You make the decision.
        </p>
      </Alert>
    </div>
  );
}
