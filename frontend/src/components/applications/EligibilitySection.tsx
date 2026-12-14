import { Card } from '../ui';
import { ChoiceRow } from './FormControls';
import type { SectionProps } from './detailsForm';

export function EligibilitySection({ form, set, errors }: SectionProps) {
  return (
    <Card aria-labelledby="elig-h">
      <h2 id="elig-h">1. Eligibility</h2>
      <fieldset className="m-0 mb-[22px] border-0 p-0">
        <legend className="mb-1.5 p-0 font-bold">Are you 18 or over and living in the UK?</legend>
        <ChoiceRow id="uk-yes" type="radio" name="uk" checked={form.ukResident} onChange={() => set({ ukResident: true })} error={errors['uk-yes']}>
          Yes
        </ChoiceRow>
        <ChoiceRow id="uk-no" type="radio" name="uk" checked={!form.ukResident} onChange={() => set({ ukResident: false })}>
          No
        </ChoiceRow>
      </fieldset>
      <fieldset className="m-0 mb-[22px] border-0 p-0">
        <legend className="mb-1.5 p-0 font-bold">Do you already hold an account with us?</legend>
        <ChoiceRow id="ex-yes" type="radio" name="existing" checked={form.existingCustomer} onChange={() => set({ existingCustomer: true })} error={errors['ex-yes']}>
          Yes
        </ChoiceRow>
        <ChoiceRow id="ex-no" type="radio" name="existing" checked={!form.existingCustomer} onChange={() => set({ existingCustomer: false })}>
          No, I am new
        </ChoiceRow>
      </fieldset>
      <p className="hint">Your answers are checked against the product rules. Answering &quot;No&quot; to the first question does not decline you on its own; we will explain your options.</p>
    </Card>
  );
}
