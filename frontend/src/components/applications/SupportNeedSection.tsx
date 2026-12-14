import { Card } from '../ui';
import { ChoiceRow } from './FormControls';
import type { SectionProps, SupportKey } from './detailsForm';

const OPTIONS: { key: SupportKey; id: string; label: string }[] = [
  { key: 'LARGE_PRINT', id: 's-print', label: 'Large print documents' },
  { key: 'EXTRA_DECISION_TIME', id: 's-time', label: 'Extra time to decide' },
  { key: 'NAMED_CONTACT', id: 's-contact', label: 'A named person to contact me' },
];

export function SupportNeedSection({ form, set, errors }: SectionProps) {
  return (
    <Card tint id="support" aria-labelledby="sup-h">
      <h2 id="sup-h">6. Support you may need (optional)</h2>
      <p>Some people need a little extra help. If you tell us, we will use it to treat you fairly. It will never be a reason for us to turn you down.</p>
      <fieldset className="m-0 mb-[22px] border-0 p-0">
        <legend className="mb-1.5 p-0 font-bold">What would help you?</legend>
        {OPTIONS.map((o) => (
          <ChoiceRow key={o.key} id={o.id} type="checkbox" checked={form.support[o.key]} onChange={(checked) => set({ support: { ...form.support, [o.key]: checked } })}>
            <strong>{o.label}</strong>
          </ChoiceRow>
        ))}
      </fieldset>
      <ChoiceRow id="s-consent" type="checkbox" checked={form.supportConsent} onChange={(checked) => set({ supportConsent: checked })} error={errors['s-consent']}>
        <strong className="block">I agree that you can record and use this information</strong>
        You will use it only to support me and to make sure a person looks at my application before any decision to decline. I can change my mind at any time.
      </ChoiceRow>
    </Card>
  );
}
