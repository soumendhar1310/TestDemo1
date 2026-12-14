import { useMutation, useQuery } from '@apollo/client';
import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { AddressSection } from '../components/applications/AddressSection';
import { ApplicationSummaryCard } from '../components/applications/ApplicationSummaryCard';
import { ChecklistCard } from '../components/applications/ChecklistCard';
import { DeclarationsSection } from '../components/applications/DeclarationsSection';
import {
  EMPTY_FORM,
  FALLBACK_SOURCES,
  FIELD_LABELS,
  fieldIdFor,
  isoToDayMonthYear,
  isoToMonthYear,
  messageFor,
  parseDayMonthYear,
  parseMonthYear,
  parseMoneyToMinor,
  toDeclarationDefs,
  type DetailsForm,
  type SupportKey,
} from '../components/applications/detailsForm';
import { EligibilitySection } from '../components/applications/EligibilitySection';
import { describeError, type DescribedError } from '../components/applications/errors';
import { ErrorSummary, type SummaryItem } from '../components/applications/ErrorSummary';
import { IncomeSection } from '../components/applications/IncomeSection';
import { PersonalDetailsSection } from '../components/applications/PersonalDetailsSection';
import { SupportNeedSection } from '../components/applications/SupportNeedSection';
import { useIdempotencyKey } from '../components/applications/useIdempotencyKey';
import { Alert, Button, ButtonLink, PageHeading, TextLink } from '../components/ui';
import {
  ApplicationDetailsDocument,
  ApplicationDocument,
  RecordSupportNeedDocument,
  SaveDetailsDocument,
} from '../graphql/applications';
import { EligibilityRequirementsDocument } from '../graphql/products';
import { useAuth } from '../lib/auth-context';

const SUPPORT_KEYS: SupportKey[] = ['LARGE_PRINT', 'EXTRA_DECISION_TIME', 'NAMED_CONTACT'];
const NAVIGATE_DELAY_MS = 1200;

export function DetailsPage() {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const navigate = useNavigate();
  const app = useQuery(ApplicationDocument, { variables: { id }, fetchPolicy: 'cache-and-network' });
  const details = useQuery(ApplicationDetailsDocument, { variables: { applicationId: id }, fetchPolicy: 'cache-and-network' });
  const productId = app.data?.application?.productId;
  const requirements = useQuery(EligibilityRequirementsDocument, { variables: { productId: productId ?? '' }, skip: !productId, errorPolicy: 'all' });
  const [save, saveState] = useMutation(SaveDetailsDocument);
  const [recordSupport] = useMutation(RecordSupportNeedDocument);
  const { keyFor, rotate } = useIdempotencyKey();

  const [form, setForm] = useState<DetailsForm>(EMPTY_FORM);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [failure, setFailure] = useState<DescribedError | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);
  const restored = useRef(false);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);

  const defs = useMemo(() => toDeclarationDefs(requirements.data?.eligibilityRequirements?.declarations), [requirements.data]);
  const sources = requirements.data?.eligibilityRequirements?.sourceOfFundsCategories?.length ? requirements.data.eligibilityRequirements.sourceOfFundsCategories : FALLBACK_SOURCES;

  // Restore what was already captured, once.
  useEffect(() => {
    const d = details.data?.applicationDetails;
    if (!d || restored.current) return;
    restored.current = true;
    const address = d.addresses.find((a) => a.isCurrent) ?? d.addresses[0];
    const declarations: Record<string, boolean> = {};
    for (const x of d.declarations) declarations[x.declarationType] = x.isAffirmed;
    const support = { LARGE_PRINT: false, EXTRA_DECISION_TIME: false, NAMED_CONTACT: false };
    let anyConsent = false;
    for (const m of d.supportNeeds) {
      if (m.consented && !m.revokedAt && (SUPPORT_KEYS as string[]).includes(m.supportNeedCategory)) {
        support[m.supportNeedCategory as SupportKey] = true;
        anyConsent = true;
      }
    }
    setForm((prev) => ({
      ...prev,
      ukResident: d.eligibility?.outcomeReasonCode !== 'NOT_UK_RESIDENT_18_PLUS',
      givenName: d.personalDetails?.givenName ?? prev.givenName,
      familyName: d.personalDetails?.familyName ?? prev.familyName,
      dob: d.personalDetails ? isoToDayMonthYear(d.personalDetails.dateOfBirth) : prev.dob,
      phone: d.personalDetails?.phone ?? prev.phone,
      addressLine1: address?.addressLine1 ?? prev.addressLine1,
      town: address?.townCity ?? prev.town,
      postcode: address?.postcode ?? prev.postcode,
      since: address ? isoToMonthYear(address.residentFrom) : prev.since,
      annualIncome: d.income ? String(d.income.annualIncomeMinor / 100) : prev.annualIncome,
      sourceOfFunds: d.income?.sourceOfFundsCategory ?? prev.sourceOfFunds,
      sourceText: d.income?.sourceOfFundsText ?? prev.sourceText,
      declarations,
      support,
      supportConsent: anyConsent,
    }));
  }, [details.data]);

  useEffect(
    () => () => {
      if (timer.current) clearTimeout(timer.current);
    },
    [],
  );

  const set = (patch: Partial<DetailsForm>) => setForm((prev) => ({ ...prev, ...patch }));

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setFailure(null);
    setNotice(null);
    const local: Record<string, string> = {};
    const dateOfBirth = parseDayMonthYear(form.dob);
    if (!dateOfBirth) local.dob = 'enter your date of birth, for example 27 03 1990';
    const residentFrom = parseMonthYear(form.since);
    if (!residentFrom) local.since = 'enter the month and year, for example 03 2021';
    const minor = parseMoneyToMinor(form.annualIncome);
    if (minor === null) local.income = 'enter your yearly income in pounds, for example 32,000';
    const wantsSupport = SUPPORT_KEYS.filter((k) => form.support[k]);
    if (wantsSupport.length > 0 && !form.supportConsent) local['s-consent'] = 'tick this box if you want us to record your support needs';
    if (Object.keys(local).length > 0 || !dateOfBirth || !residentFrom || minor === null) {
      setErrors(local);
      return;
    }

    const input = {
      applicationId: id,
      applicationVersion: app.data?.application?.version ?? null,
      idempotencyKey: keyFor(id),
      eligibilityAnswers: [
        { questionCode: 'UK_RESIDENT_18_PLUS', answer: String(form.ukResident) },
        { questionCode: 'EXISTING_CUSTOMER', answer: String(form.existingCustomer) },
      ],
      personalDetails: { givenName: form.givenName.trim(), familyName: form.familyName.trim(), dateOfBirth, phone: form.phone.trim() },
      addresses: [
        { addressLine1: form.addressLine1.trim(), townCity: form.town.trim(), postcode: form.postcode.trim(), countryCode: 'GB', residentFrom, isCurrent: true },
      ],
      income: {
        annualIncomeMinor: minor,
        currencyCode: 'GBP',
        sourceOfFundsCategory: form.sourceOfFunds,
        sourceOfFundsText: form.sourceText.trim() || null,
      },
      declarations: defs.map((d) => ({ declarationType: d.declarationType, declarationVersion: d.declarationVersion, isAffirmed: form.declarations[d.declarationType] === true })),
    };

    try {
      const result = await save({ variables: { input } });
      rotate();
      if (!result.data) throw new Error('empty response');
      setErrors({});
      const supportFailed: string[] = [];
      if (form.supportConsent) {
        for (const key of wantsSupport) {
          try {
            await recordSupport({ variables: { input: { applicationId: id, supportNeedCategory: key, consented: true } } });
          } catch {
            supportFailed.push(key);
          }
        }
      }
      if (supportFailed.length > 0) setNotice('Your details are saved, but we could not record your support needs. You can tell us again later.');
      else if (!result.data.saveDetails.eligibility.isEligible) setNotice('Your details are saved. Your answers mean this account may not be right for you; we will explain your options.');
      setSaved(true);
      timer.current = setTimeout(() => void navigate(`/apply/${id}/identity`), NAVIGATE_DELAY_MS);
    } catch (err) {
      const described = describeError(err);
      if (described.code) rotate();
      const next: Record<string, string> = {};
      for (const issue of described.fieldErrors) {
        const fieldId = fieldIdFor(issue.field, defs);
        if (fieldId && !next[fieldId]) next[fieldId] = messageFor(fieldId, issue);
      }
      setErrors(next);
      setFailure(Object.keys(next).length > 0 ? null : described);
    }
  }

  const labelFor = (fieldId: string): string => {
    if (fieldId.startsWith('declare-')) return `Declarations: ${defs[Number(fieldId.slice('declare-'.length))]?.summary ?? 'confirm this statement'}`;
    return FIELD_LABELS[fieldId] ?? 'Check this answer';
  };
  const summaryItems: SummaryItem[] = Object.entries(errors).map(([fieldId, message]) => ({ id: fieldId, text: `${labelFor(fieldId)}: ${message}` }));
  const application = app.data?.application;
  const loadError = app.error ?? details.error;

  if (!application && (app.loading || details.loading)) return <p role="status">Loading your application…</p>;
  if (!application) {
    return (
      <>
        <PageHeading title="Tell us about you" />
        {loadError ? (
          <Alert tone="err" role="alert">
            <p>
              <strong>{describeError(loadError).message}</strong>
            </p>
            {describeError(loadError).correlationId && <p className="hint">Reference for support: {describeError(loadError).correlationId}</p>}
          </Alert>
        ) : (
          <Alert tone="warn">
            <p>We could not find that application.</p>
          </Alert>
        )}
        <ButtonLink to="/" variant="secondary">
          Choose an account
        </ButtonLink>
      </>
    );
  }

  const state = saved ? 'DETAILS_CAPTURED' : application.lifecycleState;

  return (
    <>
      <PageHeading
        eyebrow="Step 2 of 6 · Eligibility and details"
        title="Tell us about you"
        lead={`We use this to check the ${application.product?.displayName ?? 'account'} is right for you and to get your application ready. Everything you enter is saved as you go. We only ask for what we need.`}
      />
      <ErrorSummary items={summaryItems} />
      {failure && (
        <Alert tone="err" role="alert">
          <p>
            <strong>{failure.message}</strong>
          </p>
          {failure.correlationId && <p className="hint">Reference for support: {failure.correlationId}</p>}
        </Alert>
      )}
      {notice && (
        <Alert tone="info" role="status">
          <p>{notice}</p>
        </Alert>
      )}
      <div className="grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
        <form className="space-y-6" aria-label="Eligibility and details form" onSubmit={(ev) => void onSubmit(ev)} noValidate>
          <EligibilitySection form={form} set={set} errors={errors} />
          <PersonalDetailsSection form={form} set={set} errors={errors} email={user?.loginName ?? ''} />
          <AddressSection form={form} set={set} errors={errors} />
          <IncomeSection form={form} set={set} errors={errors} sources={sources} />
          <DeclarationsSection form={form} set={set} errors={errors} defs={defs} />
          <SupportNeedSection form={form} set={set} errors={errors} />
          <div className="flex flex-wrap items-center gap-4">
            <Button type="submit" disabled={saveState.loading || saved}>
              Save and continue
            </Button>
            <ButtonLink to="/" variant="secondary">
              Back
            </ButtonLink>
            <TextLink href="/" onClick={(ev) => { ev.preventDefault(); void navigate('/'); }}>
              Save and finish later
            </TextLink>
          </div>
        </form>
        <aside className="space-y-6" aria-label="Application summary and help">
          <ApplicationSummaryCard
            accountName={application.product?.displayName ?? ''}
            reference={application.applicationReference}
            state={state}
            hint="When everything on this page is valid, your status moves to Details captured and you can confirm your identity."
          />
          <ChecklistCard
            id="why-h"
            title="Why we ask"
            items={[
              <>
                <strong>Eligibility</strong> checks the account is suitable for you.
              </>,
              <>
                <strong>Address and income</strong> help us meet our legal duties to know our customers.
              </>,
              <>
                <strong>Support needs</strong> help us treat you fairly. Only with your consent.
              </>,
            ]}
          />
        </aside>
      </div>
    </>
  );
}
