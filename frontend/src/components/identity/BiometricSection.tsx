import { Alert, Badge, Card } from '../ui';
import { ChoiceRow } from '../applications/FormControls';

export type BiometricChoice = 'on' | 'off' | null;

/** Wireframe 03 section B. Only a status and a device reference are sent; no template is captured. */
export function BiometricSection({
  choice,
  onChoose,
  error,
}: {
  choice: BiometricChoice;
  onChoose: (choice: 'on' | 'off') => void;
  error?: string | null;
}) {
  return (
    <Card aria-labelledby="bio-h">
      <h2 id="bio-h">B. Use your fingerprint or face to sign in next time</h2>
      <p>This is optional. It lets you return quickly and securely on this phone. Your biometric data is not stored in your application.</p>
      {error && (
        <Alert tone="err" role="alert">
          <p>
            <strong>Error: {error}</strong>
          </p>
        </Alert>
      )}
      <fieldset className="m-0 mb-[22px] border-0 p-0">
        <legend className="mb-1.5 p-0 font-bold">Biometric sign-in</legend>
        <ChoiceRow id="bio-on" type="radio" name="bio" checked={choice === 'on'} onChange={() => onChoose('on')}>
          <strong className="block">Set up biometric sign-in on this device</strong>You will be asked by your device to confirm.
        </ChoiceRow>
        <ChoiceRow id="bio-off" type="radio" name="bio" checked={choice === 'off'} onChange={() => onChoose('off')}>
          <strong className="block">Not now</strong>I will use my passcode.
        </ChoiceRow>
      </fieldset>
      {choice === 'on' && <Badge tone="info">Enrolment requested</Badge>}
    </Card>
  );
}
