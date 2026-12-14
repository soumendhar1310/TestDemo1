import { Card, Field } from '../ui';
import { SelectField, TextAreaField } from './FormControls';
import { sourceLabel, type SectionProps } from './detailsForm';

export function IncomeSection({ form, set, errors, sources }: SectionProps & { sources: string[] }) {
  return (
    <Card aria-labelledby="inc-h">
      <h2 id="inc-h">4. Income and where your money comes from</h2>
      <div className="grid gap-5 md:grid-cols-2">
        <Field id="income" label="Annual income before tax (GBP)" inputMode="decimal" value={form.annualIncome} onChange={(e) => set({ annualIncome: e.target.value })} error={errors.income} />
        <SelectField id="sof" label="Main source of the money you will pay in" value={form.sourceOfFunds} onChange={(e) => set({ sourceOfFunds: e.target.value })} error={errors.sof}>
          {sources.map((s) => (
            <option key={s} value={s}>
              {sourceLabel(s)}
            </option>
          ))}
        </SelectField>
      </div>
      <TextAreaField id="sof-t" label="Tell us a little more (optional)" value={form.sourceText} onChange={(e) => set({ sourceText: e.target.value })} />
      <p className="hint">Optional: you can choose to share account data through Open Banking to speed this up. That is a separate choice that needs your consent, and you can skip it.</p>
    </Card>
  );
}
