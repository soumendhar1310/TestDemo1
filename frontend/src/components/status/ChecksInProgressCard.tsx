import { Alert, Badge, Card } from '../ui';
import { ProgressTimeline, type TimelineStep } from './ProgressTimeline';

function formatUpdated(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  const date = d.toLocaleDateString('en-GB', { day: 'numeric', month: 'long' });
  const time = d.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' });
  return `${date}, ${time}`;
}

/** Wireframe 04 "Where your application is": the in-progress state only. */
export function ChecksInProgressCard({ steps, lastUpdatedAt }: { steps: TimelineStep[]; lastUpdatedAt: string }) {
  return (
    <Card selected aria-labelledby="now-h">
      <h2 id="now-h">Where your application is</h2>
      <Alert tone="info">
        <p>
          <strong>Checks in progress</strong>
        </p>
        <p>
          Status: <Badge tone="info">In progress</Badge> &nbsp; Last updated: {formatUpdated(lastUpdatedAt)}
        </p>
      </Alert>
      <ProgressTimeline steps={steps} />
      <p className="mt-[18px]">
        These checks run automatically in the background. We do not show their details on screen. When they finish, we will show your decision, or tell you if one of our team needs to look at your application first.
      </p>
    </Card>
  );
}

/** Wireframe 04 "What to expect". */
export function WhatToExpectCard() {
  return (
    <Card aria-labelledby="exp-h">
      <h2 id="exp-h">What to expect</h2>
      <div className="grid gap-5 md:grid-cols-3">
        <div>
          <h3>1. Checks finish</h3>
          <p>Most applications move on without any action from you.</p>
        </div>
        <div>
          <h3>2. A person may review</h3>
          <p>Sometimes one of our team needs to look at an application. That is normal. If so, we will tell you the date we aim to reply by.</p>
        </div>
        <div>
          <h3>3. You see the outcome</h3>
          <p>You will see your decision on the next screen, in plain language.</p>
        </div>
      </div>
      <p className="hint mt-3">The time we aim to take is set by us and is not a promise of a particular outcome.</p>
    </Card>
  );
}
