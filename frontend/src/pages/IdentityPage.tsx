import { useMutation, useQuery } from '@apollo/client';
import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { describeError } from '../components/applications/errors';
import { useIdempotencyKey } from '../components/applications/useIdempotencyKey';
import { BiometricSection, type BiometricChoice } from '../components/identity/BiometricSection';
import { DocumentFallbackSection, type DocumentType } from '../components/identity/DocumentFallbackSection';
import { IdentityOutcomesCard } from '../components/identity/IdentityOutcomesCard';
import { IdentityStatusCard } from '../components/identity/IdentityStatusCard';
import { PhoneCheckSection } from '../components/identity/PhoneCheckSection';
import { SignInSection } from '../components/identity/SignInSection';
import { HelpAssistantCard } from '../components/status/HelpAssistantCard';
import { Alert, ButtonLink, PageHeading } from '../components/ui';
import {
  EnrolBiometricDocument,
  IdentityStatusDocument,
  SetPasscodeDocument,
  StartIdentityCheckDocument,
  SubmitFallbackDocumentDocument,
  VerifyPasscodeDocument,
} from '../graphql/identity';
import { ApplicationStatusDocument } from '../graphql/status';
import { useAuth } from '../lib/auth-context';

export const IDENTITY_POLL_MS = 3000;
const MOVE_ON = new Set(['SCREENING', 'APPROVED']);

export function IdentityPage() {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const identity = useQuery(IdentityStatusDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });
  const status = useQuery(ApplicationStatusDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });
  const state = status.data?.applicationStatus.lifecycleState ?? identity.data?.identityStatus.applicationState ?? '';
  const watching = state === 'IDENTITY_PENDING' || state === 'SCREENING';

  // Refetched while the backend has not produced an outcome.
  const { startPolling: startStatusPolling, stopPolling: stopStatusPolling } = status;
  const { startPolling: startIdentityPolling, stopPolling: stopIdentityPolling } = identity;
  useEffect(() => {
    if (!watching) return;
    startStatusPolling(IDENTITY_POLL_MS);
    startIdentityPolling(IDENTITY_POLL_MS);
    return () => {
      stopStatusPolling();
      stopIdentityPolling();
    };
  }, [watching, startStatusPolling, stopStatusPolling, startIdentityPolling, stopIdentityPolling]);

  const [setPasscode] = useMutation(SetPasscodeDocument);
  const [verifyPasscode] = useMutation(VerifyPasscodeDocument);
  const [enrol] = useMutation(EnrolBiometricDocument);
  const [startCheck, startState] = useMutation(StartIdentityCheckDocument);
  const [submitDocument] = useMutation(SubmitFallbackDocumentDocument);
  const checkKey = useIdempotencyKey();
  const documentKey = useIdempotencyKey();

  const [passcodeSet, setPasscodeSet] = useState(false);
  const [choice, setChoice] = useState<BiometricChoice>(null);
  const [bioError, setBioError] = useState<string | null>(null);
  const [startError, setStartError] = useState<string | null>(null);

  const verification = identity.data?.identityStatus.verification ?? null;
  const failed = verification?.verificationResult === 'FAILED' && state === 'MANUAL_REVIEW';
  const serverBiometric = identity.data?.identityStatus.biometric?.enrolmentStatus ?? null;
  const shownChoice: BiometricChoice = choice ?? (serverBiometric === 'ENROLLED' ? 'on' : serverBiometric === 'NOT_ENROLLED' ? 'off' : null);

  // The outcome moves the applicant on; a failed check stays here so the referral wording is read.
  useEffect(() => {
    if (!state) return;
    if (MOVE_ON.has(state) || (state === 'MANUAL_REVIEW' && !failed)) void navigate(`/apply/${id}/status`, { replace: true });
  }, [state, failed, id, navigate]);

  async function onSetPasscode(passcode: string) {
    await setPasscode({ variables: { input: { passcode } } });
    await verifyPasscode({ variables: { input: { passcode } } });
    setPasscodeSet(true);
  }

  async function onChoose(next: 'on' | 'off') {
    const applicantId = user?.applicantId;
    if (!applicantId) return;
    setBioError(null);
    const previous = choice;
    setChoice(next);
    try {
      await enrol({
        variables: {
          input: {
            applicantId,
            enrolmentStatus: next === 'on' ? 'ENROLLED' : 'NOT_ENROLLED',
            secureStoreReference: next === 'on' ? `device-secure-store/${applicantId}` : null,
          },
        },
      });
      await identity.refetch();
    } catch (e) {
      setChoice(previous);
      setBioError(describeError(e).message);
    }
  }

  async function onStart() {
    setStartError(null);
    try {
      await startCheck({ variables: { input: { applicationId: id, idempotencyKey: checkKey.keyFor(id) } } });
      checkKey.rotate();
      await Promise.all([status.refetch(), identity.refetch()]);
    } catch (e) {
      const described = describeError(e);
      if (described.code) checkKey.rotate();
      setStartError(described.message);
    }
  }

  async function onSubmitDocument(input: { documentType: DocumentType; expiryDate: string; captureReference: string }) {
    try {
      await submitDocument({ variables: { input: { applicationId: id, ...input, idempotencyKey: documentKey.keyFor(`${id}|${input.documentType}|${input.expiryDate}`) } } });
    } catch (e) {
      if (describeError(e).code) documentKey.rotate();
      throw e;
    }
    documentKey.rotate();
    await Promise.all([status.refetch(), identity.refetch()]);
  }

  const loadError = status.error ?? identity.error;
  if (!state && (status.loading || identity.loading)) return <p role="status">Loading your identity check…</p>;
  if (!state) {
    return (
      <>
        <PageHeading title="Confirm who you are" />
        <Alert tone={loadError ? 'err' : 'warn'} role={loadError ? 'alert' : 'status'}>
          <p>
            <strong>{loadError ? describeError(loadError).message : 'We could not find that application.'}</strong>
          </p>
        </Alert>
        <ButtonLink to="/" variant="secondary">
          Choose an account
        </ButtonLink>
      </>
    );
  }

  const document = identity.data?.identityStatus.documents[0] ?? null;

  return (
    <>
      <PageHeading
        eyebrow="Step 3 of 6 · Identity"
        title="Confirm who you are"
        lead="We need to be sure it is really you. Sign in, set a passcode, and use your phone to check your identity. If that does not work, you can use your passport or driving licence instead. You will not lose your progress."
      />
      <div className="grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="space-y-6">
          <SignInSection email={user?.loginName ?? ''} passcodeSet={passcodeSet} onSetPasscode={onSetPasscode} />
          <BiometricSection choice={shownChoice} onChoose={(c) => void onChoose(c)} error={bioError} />
          <PhoneCheckSection
            state={state}
            result={verification?.verificationResult ?? null}
            busy={startState.loading}
            error={startError}
            onStart={() => void onStart()}
            onRefresh={() => void Promise.all([status.refetch(), identity.refetch()])}
          />
          <DocumentFallbackSection onSubmit={onSubmitDocument} />
        </div>
        <aside className="space-y-6" aria-label="Identity status and help">
          <IdentityStatusCard
            view={{
              state,
              passcodeSet,
              biometric: serverBiometric ?? (choice === 'on' ? 'ENROLLED' : choice === 'off' ? 'NOT_ENROLLED' : null),
              verification: verification?.verificationResult ?? null,
              document: document ? { documentType: document.documentType, validationStatus: document.validationStatus } : null,
            }}
          />
          <IdentityOutcomesCard failed={failed} replyBy={status.data?.applicationStatus.replyBy} />
          <HelpAssistantCard id="help" title="Need help?" linkText="Ask for support" href="#support">
            You can ask for large print, extra time or a named contact at any point.
          </HelpAssistantCard>
        </aside>
      </div>
    </>
  );
}
