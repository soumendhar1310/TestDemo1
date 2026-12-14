import { Link } from 'react-router-dom';
import { Card, Field } from '../ui';

export interface Registration {
  givenName: string;
  familyName: string;
  email: string;
  password: string;
}

export const EMPTY_REGISTRATION: Registration = { givenName: '', familyName: '', email: '', password: '' };

/** Design-missing: the details an anonymous visitor gives so we can save their application. */
export function RegistrationCard({ value, onChange, errors }: { value: Registration; onChange: (next: Registration) => void; errors: Partial<Record<keyof Registration, string>> }) {
  const set = (key: keyof Registration) => (e: React.ChangeEvent<HTMLInputElement>) => onChange({ ...value, [key]: e.target.value });
  return (
    <Card tint aria-labelledby="reg-h" className="mt-6">
      <h2 id="reg-h" className="text-[22px]">
        Create your sign-in
      </h2>
      <p>We use this to save your application so you can come back to it. Already registered? <Link className="link" to="/login">Sign in</Link></p>
      <div className="grid gap-5 md:grid-cols-2">
        <Field id="reg-given" label="Given name" autoComplete="given-name" value={value.givenName} onChange={set('givenName')} error={errors.givenName} />
        <Field id="reg-family" label="Family name" autoComplete="family-name" value={value.familyName} onChange={set('familyName')} error={errors.familyName} />
      </div>
      <Field id="reg-email" label="Email address" type="email" autoComplete="email" value={value.email} onChange={set('email')} error={errors.email} />
      <Field id="reg-password" label="Password" type="password" autoComplete="new-password" hint="Use 12 to 128 characters." value={value.password} onChange={set('password')} error={errors.password} />
    </Card>
  );
}
