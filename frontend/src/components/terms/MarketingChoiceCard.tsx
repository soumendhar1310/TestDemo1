import { Button, Card, cn } from '../ui';

/** Wireframe 06 card 2. A separate choice that never gates opening; "Save my choices" records it with the terms. */
export function MarketingChoiceCard({
  value,
  onChange,
  onSave,
  canSave,
  saving,
  saved,
  error,
}: {
  value: boolean;
  onChange: (v: boolean) => void;
  onSave: () => void;
  canSave: boolean;
  saving: boolean;
  saved: boolean;
  error?: string;
}) {
  const opt = (id: string, checked: boolean, v: boolean, text: string) => (
    <div className={cn('mb-3 flex items-start gap-3.5 rounded-lg border-2 p-4', checked ? 'border-primary bg-primary-soft' : 'border-line bg-white')}>
      <input id={id} name="marketing" type="radio" className="mt-1 h-6 w-6 flex-none accent-primary" checked={checked} disabled={saved} onChange={() => onChange(v)} />
      <label htmlFor={id} className="m-0 font-normal">
        <strong>{text}</strong>
      </label>
    </div>
  );
  return (
    <Card aria-labelledby="mkt-h">
      <h2 id="mkt-h">2. How we contact you about offers</h2>
      <p className="hint">This is your own choice. It is separate from the terms. Your account opens whichever you choose.</p>
      <fieldset className="m-0 mb-5 border-0 p-0">
        <legend className="mb-1.5 p-0 font-bold">Would you like to hear about other products and offers?</legend>
        {opt('m-yes', value, true, 'Yes, you can contact me')}
        {opt('m-no', !value, false, 'No, do not contact me about offers')}
      </fieldset>
      {error && (
        <p className="error-text" role="alert">
          {error}
        </p>
      )}
      {saved ? (
        <p role="status">
          <strong>Your terms and choice are saved.</strong>
        </p>
      ) : (
        <Button type="button" variant="secondary" onClick={onSave} disabled={!canSave || saving}>
          Save my choices
        </Button>
      )}
    </Card>
  );
}
