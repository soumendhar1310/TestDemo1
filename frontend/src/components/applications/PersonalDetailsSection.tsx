import { Card, Field } from '../ui';
import { SelectField } from './FormControls';
import type { SectionProps } from './detailsForm';

export function PersonalDetailsSection({ form, set, errors, email }: SectionProps & { email: string }) {
  return (
    <Card aria-labelledby="pd-h">
      <h2 id="pd-h">2. Personal details</h2>
      <div className="grid gap-5 md:grid-cols-3">
        <SelectField id="title" label="Title" value={form.title} onChange={(e) => set({ title: e.target.value })}>
          <option>Ms</option>
          <option>Mr</option>
          <option>Mx</option>
        </SelectField>
        <Field id="first" label="First name" autoComplete="given-name" value={form.givenName} onChange={(e) => set({ givenName: e.target.value })} error={errors.first} />
        <Field id="last" label="Last name" autoComplete="family-name" value={form.familyName} onChange={(e) => set({ familyName: e.target.value })} error={errors.last} />
      </div>
      <div className="grid gap-5 md:grid-cols-2">
        <Field id="dob" label="Date of birth" hint="For example 27 03 1990" autoComplete="bday" value={form.dob} onChange={(e) => set({ dob: e.target.value })} error={errors.dob} />
        <Field id="phone" label="Mobile number" type="tel" autoComplete="tel" value={form.phone} onChange={(e) => set({ phone: e.target.value })} error={errors.phone} />
      </div>
      <Field id="email" label="Email address" type="email" autoComplete="email" value={email} readOnly hint="This is the address you sign in with." />
    </Card>
  );
}
