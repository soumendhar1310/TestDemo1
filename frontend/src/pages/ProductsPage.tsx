import { useMutation, useQuery } from '@apollo/client';
import { useMemo, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { WhatYouWillNeed } from '../components/applications/ChecklistCard';
import { describeError, type DescribedError } from '../components/applications/errors';
import { EMPTY_REGISTRATION, RegistrationCard, type Registration } from '../components/applications/RegistrationCard';
import { ResumeCard, ResumeCodeCard } from '../components/applications/ResumeCard';
import { TERMINAL_STATES } from '../components/applications/status';
import { useIdempotencyKey } from '../components/applications/useIdempotencyKey';
import { ComparisonTable } from '../components/products/ComparisonTable';
import { ProductOption } from '../components/products/ProductOption';
import { Alert, Button, Card, PageHeading, TextLink } from '../components/ui';
import { MyApplicationsDocument, ResumeApplicationDocument, StartApplicationDocument } from '../graphql/applications';
import { ProductsDocument } from '../graphql/products';
import { useAuth } from '../lib/auth-context';
import { setSession } from '../lib/session';

function ErrorAlert({ error }: { error: DescribedError }) {
  return (
    <Alert tone="err" role="alert">
      <p>
        <strong>{error.message}</strong>
      </p>
      {error.correlationId && <p className="hint">Reference for support: {error.correlationId}</p>}
    </Alert>
  );
}

export function ProductsPage() {
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const products = useQuery(ProductsDocument);
  const mine = useQuery(MyApplicationsDocument, { skip: !isAuthenticated });
  const [start, startState] = useMutation(StartApplicationDocument);
  const [resume, resumeState] = useMutation(ResumeApplicationDocument);
  const { keyFor, rotate } = useIdempotencyKey();
  const [chosen, setChosen] = useState<string | null>(null);
  const [registration, setRegistration] = useState<Registration>(EMPTY_REGISTRATION);
  const [regErrors, setRegErrors] = useState<Partial<Record<keyof Registration, string>>>({});
  const [failure, setFailure] = useState<DescribedError | null>(null);

  const catalogue = useMemo(() => (products.data?.products.items ?? []).filter((p) => p.productType !== 'BASIC_BANK'), [products.data]);
  const open = useMemo(() => (mine.data?.myApplications.items ?? []).find((a) => !TERMINAL_STATES.has(a.lifecycleState)) ?? null, [mine.data]);
  const selectedId = chosen ?? open?.productId ?? catalogue[0]?.id ?? null;

  function validate(): boolean {
    if (isAuthenticated) return true;
    const next: Partial<Record<keyof Registration, string>> = {};
    if (!registration.givenName.trim()) next.givenName = 'enter your given name';
    if (!registration.familyName.trim()) next.familyName = 'enter your family name';
    if (!/^\S+@\S+\.\S+$/.test(registration.email.trim())) next.email = 'enter a valid email address';
    if (registration.password.length < 12 || registration.password.length > 128) next.password = 'use 12 to 128 characters';
    setRegErrors(next);
    return Object.keys(next).length === 0;
  }

  async function begin(productId: string) {
    setFailure(null);
    try {
      const result = await start({
        variables: {
          input: {
            productId,
            idempotencyKey: keyFor(productId),
            ...(isAuthenticated
              ? {}
              : { registration: { givenName: registration.givenName.trim(), familyName: registration.familyName.trim(), email: registration.email.trim(), password: registration.password } }),
          },
        },
      });
      const payload = result.data?.startApplication;
      if (!payload) throw new Error('empty response');
      rotate();
      if (payload.session) setSession({ token: payload.session.token, expiresAt: payload.session.expiresAt, principal: payload.session.principal });
      void navigate(`/apply/${payload.application.id}/details`);
    } catch (e) {
      const described = describeError(e);
      if (described.code) rotate();
      setFailure(described);
    }
  }

  function onSubmit(e: FormEvent) {
    e.preventDefault();
    if (selectedId && validate()) void begin(selectedId);
  }

  async function resumeWithCode(token: string) {
    setFailure(null);
    try {
      const result = await resume({ variables: { input: { resumptionToken: token } } });
      const payload = result.data?.resumeApplication;
      if (!payload) throw new Error('empty response');
      if (payload.session) setSession({ token: payload.session.token, expiresAt: payload.session.expiresAt, principal: payload.session.principal });
      void navigate(`/apply/${payload.application.id}/details`);
    } catch (e) {
      setFailure(describeError(e));
    }
  }

  const busy = startState.loading || resumeState.loading;

  return (
    <>
      <PageHeading
        eyebrow="Step 1 of 6 · Discover"
        title="Choose the account that suits you"
        lead="Compare our current and savings accounts, including the interest rate and how you can get to your money. Pick one to start your application. You can stop at any time and come back later."
      />
      {failure && <ErrorAlert error={failure} />}
      <div className="grid items-start gap-8 lg:grid-cols-[2fr_1fr]">
        <div className="space-y-6">
          {products.loading && (
            <p role="status">Loading accounts…</p>
          )}
          {products.error && <ErrorAlert error={describeError(products.error)} />}
          {catalogue.length > 0 && (
            <>
              <Card aria-labelledby="choose-h">
                <h2 id="choose-h">Select an account</h2>
                <form onSubmit={onSubmit} aria-describedby="choose-hint" noValidate>
                  <fieldset className="m-0 mb-[22px] border-0 p-0">
                    <legend className="mb-1.5 p-0 font-bold">Which account would you like to open?</legend>
                    <p className="hint" id="choose-hint">
                      Choose one. You can compare the rate and access terms in the table below before you start.
                    </p>
                    {catalogue.map((p) => (
                      <ProductOption key={p.id} product={p} selected={p.id === selectedId} onSelect={() => setChosen(p.id)} />
                    ))}
                  </fieldset>
                  {!isAuthenticated && <RegistrationCard value={registration} onChange={setRegistration} errors={regErrors} />}
                  <div className="mt-6 flex flex-wrap items-center gap-4">
                    <Button type="submit" disabled={busy || !selectedId}>
                      Start my application
                    </Button>
                    <TextLink href="#compare">Compare accounts again</TextLink>
                  </div>
                  <p className="hint mt-3.5">When you start, we save one application for you with the account you chose. It is saved automatically as you go.</p>
                </form>
              </Card>
              <ComparisonTable products={catalogue} />
            </>
          )}
          {!products.loading && !products.error && catalogue.length === 0 && (
            <Alert tone="info">
              <p>There are no accounts available to open at the moment.</p>
            </Alert>
          )}
        </div>
        <aside className="space-y-6" aria-label="Resume and what you will need">
          {isAuthenticated && open && (
            <ResumeCard
              application={{
                id: open.id,
                applicationReference: open.applicationReference,
                startedAt: open.startedAt,
                lifecycleState: open.lifecycleState,
                productName: open.product?.displayName ?? 'account you chose',
              }}
              busy={busy}
              onResume={() => void begin(open.productId)}
            />
          )}
          {!isAuthenticated && <ResumeCodeCard busy={busy} onResume={(t) => void resumeWithCode(t)} />}
          <WhatYouWillNeed />
          <Card aria-labelledby="sup-h">
            <h2 id="sup-h" className="text-[22px]">
              Need something different?
            </h2>
            <p>If you would like large print, more time, or a named person to contact, tell us in the next step. It will never count against you.</p>
          </Card>
        </aside>
      </div>
    </>
  );
}
