import { useState, type FormEvent } from 'react';
import { Alert, Badge, Button, Card, Field } from '../ui';
import { statusBadge } from './status';

export interface ResumeSummary {
  id: string;
  applicationReference: string;
  startedAt: string;
  lifecycleState: string;
  productName: string;
}

function startedOn(iso: string): string {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('en-GB', { day: 'numeric', month: 'long' });
}

/** Shown when the signed-in applicant already has a non-terminal application. */
export function ResumeCard({ application, onResume, busy }: { application: ResumeSummary; onResume: () => void; busy?: boolean }) {
  const badge = statusBadge(application.lifecycleState);
  const date = startedOn(application.startedAt);
  return (
    <Card tint aria-labelledby="resume-h">
      <h2 id="resume-h" className="text-[22px]">
        Welcome back
      </h2>
      <Alert tone="info" role="status">
        <p>
          We found an application you started{date ? ` on ${date}` : ''} for the <strong>{application.productName}</strong>.
        </p>
      </Alert>
      <dl className="m-0 grid grid-cols-[110px_1fr] gap-x-4 gap-y-2">
        <dt className="font-bold text-muted">Reference</dt>
        <dd className="m-0">{application.applicationReference}</dd>
        <dt className="font-bold text-muted">Status</dt>
        <dd className="m-0">
          <Badge tone={badge.tone}>{badge.label}</Badge>
        </dd>
      </dl>
      <div className="mt-6 flex flex-wrap items-center gap-4">
        <Button type="button" variant="secondary" onClick={onResume} disabled={busy}>
          Resume this application
        </Button>
      </div>
      <p className="hint mt-3">Resuming restores what you already entered. It does not create a second application.</p>
    </Card>
  );
}

/** Design-missing control for visitors who are not signed in: resume with the code we gave them. */
export function ResumeCodeCard({ onResume, busy, error }: { onResume: (token: string) => void; busy?: boolean; error?: string }) {
  const [token, setToken] = useState('');
  function submit(e: FormEvent) {
    e.preventDefault();
    if (token.trim()) onResume(token.trim());
  }
  return (
    <Card tint aria-labelledby="resume-code-h">
      <h2 id="resume-code-h" className="text-[22px]">
        Welcome back
      </h2>
      <form onSubmit={submit} noValidate>
        <Field id="resume-code" label="Resume code" hint="Paste the code you were given when you saved your application." value={token} onChange={(e) => setToken(e.target.value)} autoComplete="off" error={error} />
        <Button type="submit" variant="secondary" disabled={busy || !token.trim()}>
          Resume this application
        </Button>
      </form>
      <p className="hint mt-3">Resuming restores what you already entered. It does not create a second application.</p>
    </Card>
  );
}
