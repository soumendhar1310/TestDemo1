import { useQuery } from '@apollo/client';
import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { describeError } from '../components/applications/errors';
import { statusBadge, TERMINAL_STATES } from '../components/applications/status';
import { AskQuestionForm } from '../components/status/AskQuestionForm';
import { ChecksInProgressCard, WhatToExpectCard } from '../components/status/ChecksInProgressCard';
import { DecisionPanel } from '../components/status/DecisionPanel';
import { DelayedChecksCard } from '../components/status/DelayedChecksCard';
import { HelpAssistantCard } from '../components/status/HelpAssistantCard';
import { OutcomesCard } from '../components/status/OutcomesCard';
import { buildTimeline } from '../components/status/ProgressTimeline';
import { Alert, Badge, Button, ButtonLink, Card, PageHeading } from '../components/ui';
import { ApplicationStatusDocument, StatusOverviewDocument } from '../graphql/status';

/** The backend sends no polling interval, so the policy default applies. */
export const DEFAULT_POLL_MS = 5000;
/** States after which the checks are over and polling stops. */
export const DECISION_STATES = new Set(['APPROVED', 'MANUAL_REVIEW', ...TERMINAL_STATES]);

const SUPPORT_LABEL: Record<string, string> = { LARGE_PRINT: 'Large print', EXTRA_DECISION_TIME: 'Extra time to decide', NAMED_CONTACT: 'Named contact' };

function formatDate(iso: string): string {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('en-GB', { day: 'numeric', month: 'long' });
}

export function StatusPage({ pollMs = DEFAULT_POLL_MS }: { pollMs?: number }) {
  const { id = '' } = useParams();
  const status = useQuery(ApplicationStatusDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });
  const overview = useQuery(StatusOverviewDocument, { variables: { id, applicationId: id }, fetchPolicy: 'cache-and-network', errorPolicy: 'all' });
  const [asking, setAsking] = useState(false);
  const current = status.data?.applicationStatus;
  const decided = current ? DECISION_STATES.has(current.lifecycleState) : false;

  const { startPolling, stopPolling } = status;
  useEffect(() => {
    if (!current || decided) {
      stopPolling();
      return;
    }
    startPolling(pollMs);
    return stopPolling;
  }, [current, decided, pollMs, startPolling, stopPolling]);

  if (!current && status.loading) return <p role="status">Loading your application status…</p>;
  if (!current) {
    return (
      <>
        <PageHeading title="We are checking your application" />
        <Alert tone="err" role="alert">
          <p>
            <strong>{status.error ? describeError(status.error).message : 'We could not find that application.'}</strong>
          </p>
        </Alert>
        <ButtonLink to="/" variant="secondary">
          Back to start
        </ButtonLink>
      </>
    );
  }

  const application = overview.data?.application;
  const badge = statusBadge(current.lifecycleState);
  const support = (overview.data?.applicationDetails?.supportNeeds ?? []).filter((m) => m.consented && !m.revokedAt);
  const steps = buildTimeline(current.identityProgress, current.checksProgress, current.lifecycleState);
  const replyBy = current.replyBy ? formatDate(current.replyBy) : null;
  const inReview = current.lifecycleState === 'MANUAL_REVIEW';

  return (
    <>
      {decided ? (
        <PageHeading eyebrow="Step 5 of 6 · Decision and status" title="Your application status" lead="This page shows where your application is and, when it is ready, our decision." />
      ) : (
        <PageHeading
          eyebrow="Step 4 of 6 · Application progress"
          title="We are checking your application"
          lead="There is nothing you need to do right now. We are running the standard checks that every application goes through. You can close this page and come back. We will keep your place."
        />
      )}
      <div className="grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="space-y-6">
          {decided ? (
            <DecisionPanel
              applicationId={id}
              state={current.lifecycleState}
              replyBy={replyBy}
              productName={application?.product?.displayName ?? 'account'}
              onRefresh={() => void status.refetch()}
            />
          ) : (
            <>
              <ChecksInProgressCard steps={steps} lastUpdatedAt={current.lastUpdatedAt} />
              <WhatToExpectCard />
              {current.checksDelayed && <DelayedChecksCard />}
              <div className="flex flex-wrap items-center gap-4">
                <Button type="button" onClick={() => void status.refetch()}>
                  Refresh my status
                </Button>
                <ButtonLink to="/" variant="secondary">
                  Save and exit
                </ButtonLink>
              </div>
            </>
          )}
        </div>
        <aside className="space-y-6" aria-label="Application summary and help">
          <Card tint aria-labelledby="sum-h">
            <h2 id="sum-h" className="text-[22px]">
              Your application
            </h2>
            <dl className="m-0 grid grid-cols-[110px_1fr] gap-x-4 gap-y-2">
              <dt className="font-bold text-muted">Account</dt>
              <dd className="m-0">{application?.product?.displayName ?? ''}</dd>
              <dt className="font-bold text-muted">Reference</dt>
              <dd className="m-0">{current.applicationReference}</dd>
              <dt className="font-bold text-muted">Status</dt>
              <dd className="m-0">
                <Badge tone={badge.tone}>{badge.label}</Badge>
              </dd>
              {inReview ? (
                <>
                  <dt className="font-bold text-muted">Reply by</dt>
                  <dd className="m-0">{replyBy ?? ''}</dd>
                </>
              ) : (
                <>
                  <dt className="font-bold text-muted">Started</dt>
                  <dd className="m-0">{application ? formatDate(application.startedAt) : ''}</dd>
                </>
              )}
            </dl>
          </Card>
          {decided && <OutcomesCard />}
          <Card id="support" aria-labelledby="supp-h">
            <h2 id="supp-h" className="text-[22px]">
              Support for you
            </h2>
            <ul className="m-0 list-none p-0">
              {support.length === 0 && <li className="py-3">No extra support requested.</li>}
              {support.map((m) => (
                <li key={m.id} className="flex items-start gap-3 border-b border-line py-3 last:border-b-0">
                  <span>
                    {SUPPORT_LABEL[m.supportNeedCategory] ?? m.supportNeedCategory}: <strong>requested</strong>
                  </span>
                </li>
              ))}
            </ul>
            <p className="hint mt-2.5">Asking for support does not slow down or count against your application.</p>
          </Card>
          <HelpAssistantCard
            id="help"
            title="Questions?"
            linkText="Ask a question"
            href="#assistant"
            onActivate={() => setAsking(true)}
            extra={asking ? <AskQuestionForm applicationId={id} /> : null}
          >
            Our help assistant can answer general questions about your application. It cannot approve, decline or change anything about your application. A person makes every decision.
          </HelpAssistantCard>
        </aside>
      </div>
    </>
  );
}
