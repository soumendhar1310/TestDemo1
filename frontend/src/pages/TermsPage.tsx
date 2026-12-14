import { useMutation, useQuery } from '@apollo/client';
import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { describeError } from '../components/applications/errors';
import { useIdempotencyKey } from '../components/applications/useIdempotencyKey';
import { statusBadge } from '../components/applications/status';
import { AccountOpenedCard } from '../components/terms/AccountOpenedCard';
import type { CopState } from '../components/terms/CopResultAlert';
import { FundingCard, type FundingValues } from '../components/terms/FundingCard';
import { MarketingChoiceCard } from '../components/terms/MarketingChoiceCard';
import { OpeningChecklistCard, type ChecklistItem } from '../components/terms/OpeningChecklistCard';
import { TermsCard } from '../components/terms/TermsCard';
import { Alert, Badge, Card, PageHeading } from '../components/ui';
import { useAuth } from '../lib/auth-context';
import {
  AcceptTermsDocument,
  AccountDocument,
  CurrentTermsDocument,
  OpeningReadinessDocument,
  PayeesDocument,
  RequestAccountOpeningDocument,
  SubmitFundingDocument,
  SubmitPayeeDocument,
  TermsOverviewDocument,
} from '../graphql/terms';

export const ACCOUNT_POLL_MS = 1000;

const GATE_LABEL: Record<string, string> = {
  IDENTITY_PASSED: 'Identity confirmed',
  SANCTIONS_PASSED: 'Application checks passed',
  REFERRAL_RESOLVED: 'Decision',
  CURRENT_TERMS_ACCEPTED: 'Terms accepted',
  ALL_DISCLOSURES_EVIDENCED: 'Terms and information accepted',
  COP_RECORDED_WHERE_LINKED: 'Funding account name check',
};

function toMinor(amount: string): number | null {
  const m = /^\s*(\d{1,9})(?:\.(\d{1,2}))?\s*$/.exec(amount);
  if (!m) return null;
  return Number(m[1]) * 100 + Number((m[2] ?? '').padEnd(2, '0') || '0');
}

function maskedOf(account: { identifiers: { identifierType: string; maskedValue: string }[] }, type: string): string {
  return account.identifiers.find((i) => i.identifierType === type)?.maskedValue ?? '';
}

/** Wireframe 06: terms, marketing choice, funding with the name check, and opening. */
export function TermsPage({ pollMs = ACCOUNT_POLL_MS }: { pollMs?: number }) {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const overview = useQuery(TermsOverviewDocument, { variables: { id }, fetchPolicy: 'cache-and-network' });
  const application = overview.data?.application;
  const productId = application?.productId;
  const terms = useQuery(CurrentTermsDocument, { variables: { productId: productId ?? '' }, skip: !productId });
  const payees = useQuery(PayeesDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });
  const readiness = useQuery(OpeningReadinessDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });
  const account = useQuery(AccountDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });

  const [acceptTerms, acceptState] = useMutation(AcceptTermsDocument);
  const [submitPayee, payeeState] = useMutation(SubmitPayeeDocument);
  const [submitFunding] = useMutation(SubmitFundingDocument);
  const [requestOpening, openState] = useMutation(RequestAccountOpeningDocument);

  const termsKey = useIdempotencyKey();
  const payeeKey = useIdempotencyKey();
  const fundingKey = useIdempotencyKey();
  const openKey = useRef<string | null>(null);

  const [accepted, setAccepted] = useState(false);
  const [marketing, setMarketing] = useState(false);
  const [saved, setSaved] = useState(false);
  const [termsError, setTermsError] = useState<string>();
  const [values, setValues] = useState<FundingValues>({ payeeName: '', sortCode: '', accountNumber: '', amount: '' });
  const [fieldErrors, setFieldErrors] = useState<Partial<Record<keyof FundingValues, string>>>({});
  const [copState, setCopState] = useState<CopState | null>(null);
  const [fundingMessage, setFundingMessage] = useState<string>();
  const [failingGates, setFailingGates] = useState<string[]>([]);
  const [openError, setOpenError] = useState<string>();
  const [requested, setRequested] = useState(false);

  useEffect(() => {
    if (user?.displayName) setValues((v) => (v.payeeName ? v : { ...v, payeeName: user.displayName }));
  }, [user?.displayName]);

  const { startPolling, stopPolling } = account;
  const opened = Boolean(account.data?.account);
  useEffect(() => {
    if (requested && !opened) {
      startPolling(pollMs);
      return stopPolling;
    }
    stopPolling();
  }, [requested, opened, pollMs, startPolling, stopPolling]);

  if (!application && overview.loading) return <p role="status">Loading your terms…</p>;
  if (!application) {
    return (
      <>
        <PageHeading title="Review your terms and open your account" />
        <Alert tone="err" role="alert">
          <p>
            <strong>{overview.error ? describeError(overview.error).message : 'We could not find that application.'}</strong>
          </p>
        </Alert>
      </>
    );
  }

  const productName = application.product?.displayName ?? 'account';
  const openedAccount = account.data?.account ?? null;
  const gates = readiness.data?.openingReadiness.gates ?? [];
  const passed = (code: string) => gates.find((g) => g.gate === code)?.passed === true;
  const termsDone = passed('CURRENT_TERMS_ACCEPTED') && passed('ALL_DISCLOSURES_EVIDENCED');
  const linkedPayee = payees.data?.payees.find((p) => p.linked);
  const lastPayee = payees.data?.payees[payees.data.payees.length - 1];
  const storedCop = lastPayee?.copResult?.matchClassification;
  const shownCop: CopState | null = copState ?? (linkedPayee ? 'MATCH' : storedCop && storedCop !== 'NOT_CHECKED' ? (storedCop as CopState) : null);
  const approved = application.lifecycleState === 'APPROVED' || application.lifecycleState === 'ACCOUNT_OPENED';
  const openingAllowed = readiness.data?.openingReadiness.openingAllowed === true && Boolean(linkedPayee) && !requested;
  const badge = statusBadge(application.lifecycleState);

  const checklist: ChecklistItem[] = [
    { label: 'Identity confirmed', detail: passed('IDENTITY_PASSED') ? 'Complete.' : 'Waiting.', done: passed('IDENTITY_PASSED') },
    { label: 'Application checks passed', detail: passed('SANCTIONS_PASSED') ? 'Complete.' : 'Waiting.', done: passed('SANCTIONS_PASSED') },
    { label: 'Decision', detail: approved ? 'Approved.' : 'Waiting.', done: approved },
    { label: 'Terms accepted', detail: termsDone ? `Version ${(terms.data?.currentTerms.versionNumber ?? '').replace(/^v/i, '')}.`.replace(' .', '.') : 'Waiting for you to accept the terms.', done: termsDone },
    {
      label: 'Funding account name check',
      detail: linkedPayee ? 'Complete.' : 'Waiting for you to confirm the details.',
      done: Boolean(linkedPayee) && passed('COP_RECORDED_WHERE_LINKED'),
    },
  ];

  async function saveChoices() {
    const current = terms.data?.currentTerms;
    if (!current) return;
    setTermsError(undefined);
    try {
      await acceptTerms({
        variables: {
          input: {
            applicationId: id,
            termsVersionId: current.termsVersionId,
            termsAccepted: true,
            acceptedDisclosureVersionIds: current.disclosures.map((d) => d.disclosureVersionId),
            marketingOptIn: marketing,
            channel: 'WEB',
            idempotencyKey: termsKey.keyFor(current.termsVersionId),
          },
        },
      });
      termsKey.rotate();
      setSaved(true);
      await readiness.refetch();
    } catch (e) {
      setTermsError(describeError(e).message);
    }
  }

  async function checkName() {
    const errors: Partial<Record<keyof FundingValues, string>> = {};
    const sort = values.sortCode.replace(/[\s-]/g, '');
    const minor = toMinor(values.amount);
    if (!values.payeeName.trim()) errors.payeeName = 'Enter the name on the account.';
    if (!/^\d{6}$/.test(sort)) errors.sortCode = 'Enter a six digit sort code.';
    if (!/^\d{8}$/.test(values.accountNumber.trim())) errors.accountNumber = 'Enter an eight digit account number.';
    if (minor === null) errors.amount = 'Enter an amount in pounds, for example 500.00.';
    setFieldErrors(errors);
    setFundingMessage(undefined);
    if (Object.keys(errors).length > 0 || minor === null) return;
    const scope = JSON.stringify([values.payeeName, sort, values.accountNumber]);
    try {
      const result = await submitPayee({
        variables: { input: { applicationId: id, payeeName: values.payeeName.trim(), accountValue: `${sort}${values.accountNumber.trim()}`, idempotencyKey: payeeKey.keyFor(scope) } },
      });
      payeeKey.rotate();
      const payload = result.data?.submitPayee;
      const match = payload?.payee.copResult?.matchClassification;
      setCopState(payload?.linked ? 'MATCH' : match === 'CLOSE_MATCH' ? 'CLOSE_MATCH' : 'NO_MATCH');
      if (payload?.linked) {
        await submitFunding({ variables: { input: { applicationId: id, amountMinor: minor, currencyCode: 'GBP', idempotencyKey: fundingKey.keyFor(`${id}:${minor}`) } } });
        fundingKey.rotate();
      }
      await Promise.all([payees.refetch(), readiness.refetch()]);
    } catch (e) {
      const described = describeError(e);
      setCopState('UNAVAILABLE');
      setFundingMessage(described.code === 'BAD_USER_INPUT' ? described.message : undefined);
    }
  }

  async function openAccount() {
    setOpenError(undefined);
    setFailingGates([]);
    openKey.current ??= globalThis.crypto.randomUUID();
    try {
      const result = await requestOpening({ variables: { input: { applicationId: id, applicationVersion: application?.version ?? 0, idempotencyKey: openKey.current } } });
      const failing = result.data?.requestAccountOpening.failingGates ?? [];
      if (failing.length > 0) {
        openKey.current = null;
        setFailingGates(failing.map((g) => GATE_LABEL[g] ?? g));
        return;
      }
      setRequested(true);
    } catch (e) {
      openKey.current = null;
      setOpenError(describeError(e).message);
    }
  }

  return (
    <>
      <PageHeading
        eyebrow="Step 6 of 6 · Terms, funding and opening"
        title="Review your terms and open your account"
        lead="Your application has been approved. Read the terms, tell us how you would like to hear from us, and add your funding details. Your account opens once everything below is complete."
      />
      <div className="grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="space-y-6">
          {!approved && !openedAccount ? (
            <Alert tone="warn">
              <p>
                <strong>Your application has not been approved yet.</strong> You can see where it is on the <Link className="link" to={`/apply/${id}/status`}>status page</Link>.
              </p>
            </Alert>
          ) : openedAccount ? (
            <AccountOpenedCard
              productName={productName}
              accountName={user?.displayName ?? ''}
              sortCode={maskedOf(openedAccount, 'SORT_CODE')}
              accountNumber={maskedOf(openedAccount, 'ACCOUNT_NUMBER')}
            />
          ) : (
            <>
              {terms.data?.currentTerms && (
                <TermsCard
                  productName={productName}
                  terms={terms.data.currentTerms}
                  rate={application.product?.rateDescription}
                  access={application.product?.accessTermsText}
                  accepted={accepted || termsDone}
                  onAccept={setAccepted}
                  locked={termsDone || saved}
                />
              )}
              {terms.error && (
                <Alert tone="err" role="alert">
                  <p>{describeError(terms.error).message}</p>
                </Alert>
              )}
              <MarketingChoiceCard
                value={marketing}
                onChange={setMarketing}
                onSave={() => void saveChoices()}
                canSave={accepted && Boolean(terms.data)}
                saving={acceptState.loading}
                saved={termsDone || saved}
                error={termsError}
              />
              <FundingCard
                values={values}
                onChange={setValues}
                onSubmit={() => void checkName()}
                cop={shownCop}
                busy={payeeState.loading}
                linked={Boolean(linkedPayee)}
                checked={shownCop !== null}
                errors={fieldErrors}
                message={fundingMessage}
              />
              <OpeningChecklistCard items={checklist} enabled={openingAllowed} onOpen={() => void openAccount()} busy={openState.loading} failingGates={failingGates} error={openError} />
              {requested && (
                <p role="status">
                  <strong>We are opening your account. This page updates when it is ready.</strong>
                </p>
              )}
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
              <dd className="m-0">{productName}</dd>
              <dt className="font-bold text-muted">Reference</dt>
              <dd className="m-0">{application.applicationReference}</dd>
              <dt className="font-bold text-muted">Status</dt>
              <dd className="m-0">
                <Badge tone={badge.tone}>{badge.label}</Badge>
              </dd>
            </dl>
          </Card>
          <Card aria-labelledby="own-h">
            <h2 id="own-h" className="text-[22px]">
              Why we need these steps
            </h2>
            <ul className="m-0 list-none p-0">
              <li className="border-b border-line py-3">
                <strong>Terms</strong> make sure you know what you are agreeing to.
              </li>
              <li className="py-3">
                <strong>Name check</strong> helps protect you and others from payments going to the wrong account.
              </li>
            </ul>
          </Card>
          <Card id="support" aria-labelledby="sp-h">
            <h2 id="sp-h" className="text-[22px]">
              Support for you
            </h2>
            <p>Large print and extra time are on your application. Take as long as you need.</p>
          </Card>
        </aside>
      </div>
    </>
  );
}
