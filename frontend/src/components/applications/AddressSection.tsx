import { Card, Field } from '../ui';
import type { SectionProps } from './detailsForm';

export function AddressSection({ form, set, errors }: SectionProps) {
  return (
    <Card aria-labelledby="addr-h">
      <h2 id="addr-h">3. Address</h2>
      <Field id="addr1" label="Address line 1" autoComplete="address-line1" value={form.addressLine1} onChange={(e) => set({ addressLine1: e.target.value })} error={errors.addr1} />
      <div className="grid gap-5 md:grid-cols-2">
        <Field id="town" label="Town or city" autoComplete="address-level2" value={form.town} onChange={(e) => set({ town: e.target.value })} error={errors.town} />
        <Field id="postcode" label="Postcode" autoComplete="postal-code" value={form.postcode} onChange={(e) => set({ postcode: e.target.value })} error={errors.postcode} />
      </div>
      <div className="grid gap-5 md:grid-cols-2">
        <Field id="since" label="Living here since" hint="For example 03 2021" value={form.since} onChange={(e) => set({ since: e.target.value })} error={errors.since} />
        <Field id="prev" label="Previous address" hint="Needed if you moved in the last 3 years" value="" disabled readOnly />
      </div>
    </Card>
  );
}
