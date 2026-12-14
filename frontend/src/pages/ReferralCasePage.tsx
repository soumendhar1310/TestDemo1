import { useMutation, useQuery } from '@apollo/client';
import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { describeError } from '../components/applications/errors';
import { AdvisoryAgentNote } from '../components/referrals/AdvisoryAgentNote';
import { CaseDetailCard, NoCaseAlert } from '../components/referrals/CaseDetailCard';
import { RecordDecisionForm, type RecordedOutcome } from '../components/referrals/RecordDecisionForm';
import { Alert, Badge, Button, PageHeading } from '../components/ui';
import { useAuth } from '../lib/auth-context';
import { AssignReferralCaseDocument, ReferralCaseDocument, RunReferralSummaryDocument } from '../graphql/referrals';

/** Wireframe 05 Part B: one case, the advisory summary and the decision form. */
export function ReferralCasePage() {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const { data, loading, error, refetch } = useQuery(ReferralCaseDocument, { variables: { id }, fetchPolicy: 'cache-and-network' });
  const [assign, assignState] = useMutation(AssignReferralCaseDocument);
  const [runSummary, summary] = useMutation(RunReferralSummaryDocument);
  const [done, setDone] = useState<RecordedOutcome | null>(null);
  const [assignError, setAssignError] = useState<string>();
  const [formKey, setFormKey] = useState(0);
  const summaryAsked = useRef<string | null>(null);

  const detail = data?.referralCase;
  const applicationId = detail?.case.applicationId;

  useEffect(() => {
    if (!applicationId || summaryAsked.current === applicationId) return;
    summaryAsked.current = applicationId;
    void runSummary({ variables: { input: { applicationId, agentType: 'REFERRAL_SUMMARY', caseId: id } } }).catch(() => undefined);
  }, [applicationId, id, runSummary]);

  if (!detail && loading) return <p role="status">Loading the case…</p>;
  if (!detail) {
    return (
      <>
        <PageHeading title="Referral case" />
        {error ? (
          <Alert tone="err" role="alert">
            <p>
              <strong>{describeError(error).message}</strong>
            </p>
          </Alert>
        ) : (
          <NoCaseAlert />
        )}
        <Link className="link" to="/analyst/queue">
          Back to the referral queue
        </Link>
      </>
    );
  }

  const marker = detail.supportNeeds.find((m) => m.consented && !m.revokedAt) ?? null;
  const review = marker ? detail.vulnerabilityReviews.find((r) => r.vulnerabilityMarkerId === marker.id) : undefined;
  const isMine = Boolean(user?.analystId) && detail.case.currentAnalystId === user?.analystId;
  const decided = done !== null || detail.case.caseStatus === 'DECIDED' || detail.case.caseStatus === 'CLOSED';
  const run = summary.data?.runAdvisoryAgent.run;

  async function assignToMe() {
    if (!user?.analystId) return;
    setAssignError(undefined);
    try {
      await assign({ variables: { input: { caseId: id, analystId: user.analystId, caseVersion: detail?.case.version ?? 0 } } });
      await refetch();
    } catch (e) {
      setAssignError(describeError(e).message);
    }
  }

  return (
    <>
      <PageHeading eyebrow="Onboarding analyst" title={`Case ${detail.case.caseReference}`} />
      <p>
        <Link className="link" to="/analyst/queue">
          Back to the referral queue
        </Link>
      </p>
      <div className="grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="space-y-4">
          <CaseDetailCard view={detail}>
            <AdvisoryAgentNote text={run?.outputText} citedSource={run?.citedSource} generatedAt={run?.startedAt} failed={Boolean(summary.error)} />
          </CaseDetailCard>
          {!isMine && !decided && (
            <div>
              <Button type="button" variant="secondary" onClick={() => void assignToMe()} disabled={assignState.loading}>
                Assign to me
              </Button>
              {assignError && (
                <p className="error-text" role="alert">
                  {assignError}
                </p>
              )}
            </div>
          )}
        </div>
        {decided ? (
          <section className="card" aria-labelledby="res-h">
            <h2 id="res-h" className="text-[22px]">
              Decision recorded
            </h2>
            <Alert tone="ok">
              <p>
                <strong>The decision has been recorded.</strong>
              </p>
            </Alert>
            <dl className="m-0 grid grid-cols-[130px_1fr] gap-x-4 gap-y-2">
              <dt className="font-bold text-muted">Outcome</dt>
              <dd className="m-0">{done?.outcome ?? detail.decisions[0]?.outcome ?? ''}</dd>
              <dt className="font-bold text-muted">Case status</dt>
              <dd className="m-0">
                <Badge tone="ok">{done?.caseStatus ?? detail.case.caseStatus}</Badge>
              </dd>
            </dl>
          </section>
        ) : (
          <RecordDecisionForm
            key={formKey}
            caseId={id}
            caseVersion={detail.case.version}
            marker={marker}
            existingReviewId={review?.id ?? null}
            basicAccountEligible={detail.eligibility?.basicAccountEligible ?? false}
            onReviewed={() => refetch()}
            onDecided={(r) => {
              setDone(r);
              void refetch();
            }}
            onCancel={() => setFormKey((k) => k + 1)}
          />
        )}
      </div>
    </>
  );
}
