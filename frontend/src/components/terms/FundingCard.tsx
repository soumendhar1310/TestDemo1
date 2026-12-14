import type { FormEvent } from 'react';
import { Button, Card, Field } from '../ui';
import { CopResultAlert, type CopState } from './CopResultAlert';

export interface FundingValues {
  payeeName: string;
  sortCode: string;
  accountNumber: string;
  amount: string;
}

/** Wireframe 06 card 3: where the first deposit comes from, with the recorded name check result. */
export function FundingCard({
  values,
  onChange,
  onSubmit,
  cop,
  busy,
  linked,
  checked,
  errors,
  message,
}: {
  values: FundingValues;
  onChange: (next: FundingValues) => void;
  onSubmit: () => void;
  cop: CopState | null;
  busy: boolean;
  linked: boolean;
  checked: boolean;
  errors: Partial<Record<keyof FundingValues, string>>;
  message?: string;
}) {
  const set = (k: keyof FundingValues) => (e: React.ChangeEvent<HTMLInputElement>) => onChange({ ...values, [k]: e.target.value });
  function submit(e: FormEvent) {
    e.preventDefault();
    onSubmit();
  }
  return (
    <Card aria-labelledby="fund-h">
      <h2 id="fund-h">3. Add your funding details</h2>
      <p>Tell us the UK bank account your first deposit will come from. We check the name before we link it.</p>
      <form onSubmit={submit} aria-label="Funding details" noValidate>
        <div className="grid gap-5 md:grid-cols-2">
          <Field id="payee" label="Name on the account" value={values.payeeName} onChange={set('payeeName')} error={errors.payeeName} disabled={linked} />
          <Field id="sort" label="Sort code" value={values.sortCode} onChange={set('sortCode')} error={errors.sortCode} disabled={linked} />
          <Field id="acct" label="Account number" value={values.accountNumber} onChange={set('accountNumber')} error={errors.accountNumber} disabled={linked} />
          <Field id="amt" label="First deposit (GBP)" value={values.amount} onChange={set('amount')} error={errors.amount} disabled={linked} />
        </div>
        {cop && <CopResultAlert state={cop} />}
        {message && (
          <p className="error-text" role="alert">
            {message}
          </p>
        )}
        {!linked && (
          <Button type="submit" variant="secondary" disabled={busy}>
            {checked ? 'Check the name again' : 'Check the name'}
          </Button>
        )}
      </form>
    </Card>
  );
}
