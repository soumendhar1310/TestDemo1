import { Button, Card } from '../ui';

export interface ChecklistItem {
  label: string;
  detail: string;
  done: boolean;
}

function Icon({ done }: { done: boolean }) {
  return (
    <svg className="h-6 w-6 flex-none" viewBox="0 0 24 24" fill="none" stroke={done ? '#1E6B3A' : '#7A5200'} strokeWidth="2" aria-hidden="true">
      <circle cx="12" cy="12" r="10" />
      <path d={done ? 'm8 12 3 3 5-6' : 'M12 6v6l4 2'} />
    </svg>
  );
}

/** Wireframe 06 card 4: the opening checklist and the button, disabled with aria-disabled until the backend allows it. */
export function OpeningChecklistCard({
  items,
  enabled,
  onOpen,
  busy,
  failingGates,
  error,
}: {
  items: ChecklistItem[];
  enabled: boolean;
  onOpen: () => void;
  busy: boolean;
  failingGates: string[];
  error?: string;
}) {
  return (
    <Card selected aria-labelledby="open-h">
      <h2 id="open-h">4. Open my account</h2>
      <p>Your account is opened only when every step below is done.</p>
      <ul className="m-0 list-none p-0" aria-label="Opening checklist">
        {items.map((i) => (
          <li key={i.label} className="flex items-start gap-3 border-b border-line py-3 last:border-b-0">
            <Icon done={i.done} />
            <span>
              <strong>{i.label}.</strong> {i.detail}
            </span>
          </li>
        ))}
      </ul>
      {error && (
        <p className="error-text" role="alert">
          {error}
        </p>
      )}
      {failingGates.length > 0 && (
        <div role="alert" className="mt-3">
          <p>
            <strong>These checks have not passed yet:</strong>
          </p>
          <ul aria-label="Checks not passed">
            {failingGates.map((g) => (
              <li key={g}>{g}</li>
            ))}
          </ul>
        </div>
      )}
      <div className="mt-6 flex flex-wrap items-center gap-4">
        <Button
          type="button"
          aria-disabled={!enabled || busy}
          className={!enabled ? 'cursor-not-allowed border-[#8A8472] bg-[#E4DFD3] text-[#4A4636]' : undefined}
          onClick={() => {
            if (enabled && !busy) onOpen();
          }}
        >
          Open my account
        </Button>
      </div>
      <p className="hint mt-2.5">This button becomes available when every item above is complete.</p>
    </Card>
  );
}
