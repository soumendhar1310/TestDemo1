import { useState, type FormEvent } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { Alert, Button, Card, Field, PageHeading } from '../components/ui';
import { useAuth } from '../lib/auth-context';

export function LoginPage() {
  const { isAuthenticated, login } = useAuth();
  const location = useLocation();
  const [loginName, setLoginName] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const hint = __SEED_HINT__;

  if (isAuthenticated) {
    const from = (location.state as { from?: string } | null)?.from;
    return <Navigate to={from ?? '/'} replace />;
  }

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setBusy(true);
    try {
      await login(loginName.trim(), password);
    } catch {
      setError('Check your login name and password and try again.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="mx-auto max-w-xl">
      <PageHeading title="Sign in" lead="Sign in to start or resume your application." />
      <Card aria-labelledby="signin-h">
        <h2 id="signin-h">Your login</h2>
        {error && (
          <Alert tone="err" role="alert">
            <p>
              <strong>{error}</strong>
            </p>
          </Alert>
        )}
        <form onSubmit={(e) => void onSubmit(e)} noValidate>
          <Field id="loginName" label="Login name" autoComplete="username" value={loginName} onChange={(e) => setLoginName(e.target.value)} required />
          <Field id="password" label="Password" type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          <Button type="submit" disabled={busy || !loginName || !password}>
            Sign in
          </Button>
        </form>
      </Card>
      {hint && (
        <Card tint className="mt-6" aria-label="Demo logins">
          <h2 className="text-[22px]">Demo logins (development only)</h2>
          <dl className="m-0 grid grid-cols-[110px_1fr] gap-x-4 gap-y-2">
            <dt className="font-bold text-muted">Applicant</dt>
            <dd className="m-0">
              {hint.applicant.loginName} / {hint.applicant.password}
            </dd>
            <dt className="font-bold text-muted">Analyst</dt>
            <dd className="m-0">
              {hint.analyst.loginName} / {hint.analyst.password}
            </dd>
          </dl>
        </Card>
      )}
    </div>
  );
}
