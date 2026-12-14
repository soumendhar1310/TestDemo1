import { useState } from 'react';
import { Alert, Badge, Card } from '../ui';

/**
 * Wireframe 03 section A. The page is already signed in (login happens on /login), so this shows
 * the success alert and the passcode form. There is no submit button in the design: the passcode is
 * saved when the confirm field is left or Enter is pressed.
 */
export function SignInSection({
  email,
  passcodeSet,
  onSetPasscode,
}: {
  email: string;
  passcodeSet: boolean;
  onSetPasscode: (passcode: string) => Promise<void>;
}) {
  const [passcode, setPasscode] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState<{ field: 'pass' | 'pass2' | 'form'; text: string } | null>(null);
  const [busy, setBusy] = useState(false);

  async function save() {
    if (busy || (!passcode && !confirm)) return;
    if (!/^\d{6,12}$/.test(passcode)) {
      setError({ field: 'pass', text: 'enter 6 to 12 digits, numbers only' });
      return;
    }
    if (passcode !== confirm) {
      if (confirm) setError({ field: 'pass2', text: 'the two passcodes do not match' });
      return;
    }
    setError(null);
    setBusy(true);
    try {
      await onSetPasscode(passcode);
      setPasscode('');
      setConfirm('');
    } catch (e) {
      setError({ field: 'form', text: e instanceof Error ? e.message : 'we could not save your passcode' });
    } finally {
      setBusy(false);
    }
  }

  const errFor = (f: 'pass' | 'pass2') => (error?.field === f ? error.text : undefined);

  return (
    <Card aria-labelledby="signin-h">
      <h2 id="signin-h">A. Sign in or create your sign-in</h2>
      <Alert tone="ok">
        <p>
          <strong>Done.</strong> You are signed in as {email}.
        </p>
      </Alert>
      {error?.field === 'form' && (
        <Alert tone="err" role="alert">
          <p>
            <strong>Error: {error.text}</strong>
          </p>
        </Alert>
      )}
      <form
        aria-label="Create passcode"
        noValidate
        onSubmit={(e) => {
          e.preventDefault();
          void save();
        }}
      >
        <div className="grid gap-5 md:grid-cols-2">
          <PasscodeField
            id="pass"
            label="Create a passcode"
            hint="6 to 12 digits. Do not use your date of birth."
            value={passcode}
            onChange={setPasscode}
            error={errFor('pass')}
            autoComplete="new-password"
          />
          <PasscodeField
            id="pass2"
            label="Confirm your passcode"
            hint="Type it again"
            value={confirm}
            onChange={setConfirm}
            onBlur={() => void save()}
            error={errFor('pass2')}
            autoComplete="new-password"
          />
        </div>
        {passcodeSet && <Badge tone="ok">Passcode set</Badge>}
      </form>
    </Card>
  );
}

function PasscodeField({
  id,
  label,
  hint,
  value,
  onChange,
  onBlur,
  error,
  autoComplete,
}: {
  id: string;
  label: string;
  hint: string;
  value: string;
  onChange: (v: string) => void;
  onBlur?: () => void;
  error?: string;
  autoComplete: string;
}) {
  const describedBy = [`${id}-hint`, error ? `${id}-error` : ''].filter(Boolean).join(' ');
  return (
    <div className="mb-[22px]">
      <label htmlFor={id}>{label}</label>
      <p className="hint" id={`${id}-hint`}>
        {hint}
      </p>
      <input
        id={id}
        type="password"
        inputMode="numeric"
        className={error ? 'input border-err border-l-8' : 'input'}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onBlur={onBlur}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy}
        autoComplete={autoComplete}
      />
      {error && (
        <p className="error-text" id={`${id}-error`}>
          Error: {error}
        </p>
      )}
    </div>
  );
}
