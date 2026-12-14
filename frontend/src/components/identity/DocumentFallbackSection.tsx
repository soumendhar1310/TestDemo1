import { useState, type FormEvent } from 'react';
import { ChoiceRow } from '../applications/FormControls';
import { Alert, Button, Card } from '../ui';
import { EXPIRED_MESSAGE, EXPIRY_FORMAT_MESSAGE, backendCodeOf, parseExpiry } from './helpers';

export type DocumentType = 'PASSPORT' | 'DRIVING_LICENCE';

/** The photo is a reference name only; the document content is never sent. */
export const CAPTURE_REFERENCE = 'passport-photo.jpg';

/** Wireframe 03 section D: the document fallback. */
export function DocumentFallbackSection({
  onSubmit,
}: {
  onSubmit: (input: { documentType: DocumentType; expiryDate: string; captureReference: string }) => Promise<void>;
}) {
  const [type, setType] = useState<DocumentType>('PASSPORT');
  const [expiry, setExpiry] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [failure, setFailure] = useState<string | null>(null);
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setFailure(null);
    setDone(false);
    const iso = parseExpiry(expiry);
    if (!iso) {
      setError(EXPIRY_FORMAT_MESSAGE);
      return;
    }
    setError(null);
    setBusy(true);
    try {
      await onSubmit({ documentType: type, expiryDate: iso, captureReference: CAPTURE_REFERENCE });
      setDone(true);
    } catch (err) {
      if (backendCodeOf(err) === 'DOCUMENT_EXPIRED') setError(EXPIRED_MESSAGE);
      else setFailure(err instanceof Error ? err.message : 'We could not submit your document. Please try again.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <Card id="fallback" aria-labelledby="fb-h">
      <h2 id="fb-h">D. Or use a passport or driving licence</h2>
      <p>Use this if the phone check could not finish, or if you prefer. We ask for the document type and expiry date, and a clear photo of the document.</p>
      {failure && (
        <Alert tone="err" role="alert">
          <p>
            <strong>{failure}</strong>
          </p>
        </Alert>
      )}
      {done && (
        <Alert tone="ok">
          <p>
            <strong>Document received.</strong> We will check it and show the result here.
          </p>
        </Alert>
      )}
      <form aria-label="Document fallback" noValidate onSubmit={(e) => void submit(e)}>
        <fieldset className="m-0 mb-[22px] border-0 p-0">
          <legend className="mb-1.5 p-0 font-bold">Which document will you use?</legend>
          <ChoiceRow id="d-pass" type="radio" name="doc" checked={type === 'PASSPORT'} onChange={() => setType('PASSPORT')}>
            <strong className="block">UK or foreign passport</strong>
          </ChoiceRow>
          <ChoiceRow id="d-lic" type="radio" name="doc" checked={type === 'DRIVING_LICENCE'} onChange={() => setType('DRIVING_LICENCE')}>
            <strong className="block">UK photocard driving licence</strong>
          </ChoiceRow>
        </fieldset>
        <div className="grid gap-5 md:grid-cols-2">
          <div className="mb-[22px]">
            <label htmlFor="exp">Expiry date</label>
            <p className="hint" id="exp-h">
              For example 31 07 2031
            </p>
            <input
              id="exp"
              type="text"
              className={error ? 'input border-err border-l-8' : 'input'}
              value={expiry}
              onChange={(e) => setExpiry(e.target.value)}
              aria-invalid={error ? true : undefined}
              aria-describedby={error ? 'exp-h exp-e' : 'exp-h'}
            />
            {error && (
              <p className="error-text" id="exp-e">
                Error: {error}
              </p>
            )}
          </div>
          <div className="mb-[22px]">
            <label htmlFor="photo">Photo of the document</label>
            <p className="hint" id="photo-h">
              Choose a clear photo with all four corners visible
            </p>
            <input id="photo" type="text" className="input" value={CAPTURE_REFERENCE} readOnly aria-describedby="photo-h" />
          </div>
        </div>
        <Button type="submit" disabled={busy}>
          Submit document
        </Button>
      </form>
    </Card>
  );
}
