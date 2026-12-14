import { useMutation } from '@apollo/client';
import { useRef, useState, type FormEvent } from 'react';
import { DecideReferralDocument, RecordVulnerabilityReviewDocument } from '../../graphql/referrals';
import { describeError } from '../applications/errors';
import { Alert, Button, cn } from '../ui';

type Outcome = 'APPROVED' | 'DECLINED' | 'REFERRED';

export interface RecordedOutcome {
  outcome: string;
  caseStatus: string;
  lifecycleState: string;
}

interface Props {
  caseId: string;
  caseVersion: number;
  /** The consented, not revoked support need that must be reviewed before a decline. */
  marker: { id: string } | null;
  existingReviewId: string | null;
  basicAccountEligible: boolean;
  onDecided: (result: RecordedOutcome) => void;
  /** Called after the review is recorded: the case version moves on, so the page reloads the case. */
  onReviewed?: () => Promise<unknown> | void;
  onCancel: () => void;
}

function Option({ id, name, checked, onChange, type, disabled, children }: { id: string; name?: string; checked: boolean; onChange: () => void; type: 'radio' | 'checkbox'; disabled?: boolean; children: React.ReactNode }) {
  return (
    <div className={cn('mb-3 flex items-start gap-3.5 rounded-lg border-2 p-4', checked ? 'border-primary bg-primary-soft' : 'border-line bg-white')}>
      <input id={id} name={name} type={type} checked={checked} onChange={onChange} disabled={disabled} className="mt-1 h-6 w-6 flex-none accent-primary" />
      <label htmlFor={id} className="m-0 font-normal">
        {children}
      </label>
    </div>
  );
}

/** Wireframe 05 Part B "Record decision". Plain-text reason only; the backend repeats every check. */
export function RecordDecisionForm({ caseId, caseVersion, marker, existingReviewId, basicAccountEligible, onDecided, onReviewed, onCancel }: Props) {
  const [outcome, setOutcome] = useState<Outcome | null>(null);
  const [reason, setReason] = useState('');
  const [reviewId, setReviewId] = useState<string | null>(existingReviewId);
  const [reviewBusy, setReviewBusy] = useState(false);
  const [reasonError, setReasonError] = useState<string>();
  const [formError, setFormError] = useState<string>();
  const [failingGates, setFailingGates] = useState<string[]>([]);
  const [review] = useMutation(RecordVulnerabilityReviewDocument);
  const [decide, decideState] = useMutation(DecideReferralDocument);

  // The version and the key live in refs so a retry after a network failure replays the same request.
  const versionRef = useRef(caseVersion);
  versionRef.current = caseVersion;
  const keyRef = useRef<string | null>(null);

  const declining = outcome === 'DECLINED';
  const needsReview = declining && marker !== null && reviewId === null;

  async function onReview(checked: boolean) {
    if (!checked || !marker || reviewId) return;
    setFormError(undefined);
    setReviewBusy(true);
    try {
      const result = await review({ variables: { input: { caseId, vulnerabilityMarkerId: marker.id, reviewOutcome: 'NO_BARRIER_TO_DECISION' } } });
      setReviewId(result.data?.recordVulnerabilityReview.review.id ?? null);
      await onReviewed?.();
    } catch (e) {
      setFormError(describeError(e).message);
    } finally {
      setReviewBusy(false);
    }
  }

  async function submit(e: FormEvent) {
    e.preventDefault();
    setFormError(undefined);
    setReasonError(undefined);
    setFailingGates([]);
    if (!outcome) {
      setFormError('Choose an outcome.');
      return;
    }
    const text = reason.trim();
    if (declining && (text === '' || /[<>]/.test(text))) {
      setReasonError('a decline needs at least one reason in plain words.');
      return;
    }
    if (needsReview) {
      setFormError('Confirm you have reviewed the consented support need before declining.');
      return;
    }
    keyRef.current ??= globalThis.crypto.randomUUID();
    try {
      const result = await decide({
        variables: {
          input: {
            caseId,
            outcome,
            caseVersion: versionRef.current,
            idempotencyKey: keyRef.current,
            ...(declining ? { declineReasons: [{ reasonText: text }], vulnerabilityReviewId: reviewId } : {}),
          },
        },
      });
      keyRef.current = null;
      const payload = result.data?.decideReferral;
      if (payload) onDecided({ outcome: payload.decision.outcome, caseStatus: payload.case.caseStatus, lifecycleState: payload.application.lifecycleState });
    } catch (err) {
      keyRef.current = null;
      const described = describeError(err);
      setFormError(described.message);
      const gates: unknown = err && typeof err === 'object' && 'graphQLErrors' in err ? (err as { graphQLErrors: { extensions?: Record<string, unknown> }[] }).graphQLErrors[0]?.extensions?.failingGates : undefined;
      if (Array.isArray(gates)) setFailingGates(gates.filter((g): g is string => typeof g === 'string'));
    }
  }

  return (
    <section className="card border-[3px] border-primary" aria-labelledby="rec-h">
      <h2 id="rec-h" className="text-[22px]">
        Record decision
      </h2>
      <form onSubmit={(e) => void submit(e)} aria-label="Record decision" noValidate>
        <fieldset className="m-0 mb-5 border-0 p-0">
          <legend className="mb-1.5 p-0 font-bold">Outcome</legend>
          <Option id="o-app" name="outcome" type="radio" checked={outcome === 'APPROVED'} onChange={() => setOutcome('APPROVED')}>
            <strong>Approve</strong>
          </Option>
          <Option id="o-dec" name="outcome" type="radio" checked={outcome === 'DECLINED'} onChange={() => setOutcome('DECLINED')}>
            <strong>Decline</strong>
          </Option>
          <Option id="o-ref" name="outcome" type="radio" checked={outcome === 'REFERRED'} onChange={() => setOutcome('REFERRED')}>
            <strong>Refer further</strong>
          </Option>
        </fieldset>
        {declining && marker && (
          <>
            <Alert tone="warn" role="alert">
              <p>This applicant has a consented support need. Confirm you have reviewed it before declining.</p>
            </Alert>
            <Option id="vul" type="checkbox" checked={reviewId !== null || reviewBusy} disabled={reviewId !== null || reviewBusy} onChange={() => void onReview(true)}>
              <strong>I have reviewed the consented support need</strong>
            </Option>
          </>
        )}
        {declining && (
          <div className="mb-[22px]">
            <label htmlFor="reason">Reason shown to the applicant</label>
            <p className="hint" id="reason-h">
              Plain language only. No formatting or markup.
            </p>
            <textarea
              id="reason"
              className={cn('input min-h-[110px]', reasonError && 'border-l-8 border-err')}
              value={reason}
              maxLength={500}
              onChange={(e) => setReason(e.target.value)}
              aria-invalid={reasonError ? true : undefined}
              aria-describedby={reasonError ? 'reason-h reason-e' : 'reason-h'}
            />
            {reasonError && (
              <p className="error-text" id="reason-e">
                Error: {reasonError}
              </p>
            )}
          </div>
        )}
        {declining && basicAccountEligible && (
          <Option id="basic" type="checkbox" checked disabled onChange={() => undefined}>
            <strong>Offer a Basic Bank Account</strong>
            The applicant meets the eligibility condition for a basic bank account. The offer is created with the decline.
          </Option>
        )}
        {formError && (
          <p className="error-text" role="alert">
            {formError}
          </p>
        )}
        {failingGates.length > 0 && (
          <ul aria-label="Gates not passed">
            {failingGates.map((g) => (
              <li key={g}>{g}</li>
            ))}
          </ul>
        )}
        <div className="mt-6 flex flex-wrap items-center gap-4">
          <Button type="submit" variant="accent" disabled={decideState.loading || reviewBusy}>
            Record decision
          </Button>
          <button type="button" className="btn bg-surface text-primary" onClick={onCancel}>
            Cancel
          </button>
        </div>
      </form>
    </section>
  );
}
