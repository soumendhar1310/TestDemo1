import { Alert } from '../ui';

export type CopState = 'MATCH' | 'CLOSE_MATCH' | 'NO_MATCH' | 'UNAVAILABLE';

/** The Confirmation of Payee outcome, in the wording of wireframe 06. */
export function CopResultAlert({ state }: { state: CopState }) {
  if (state === 'MATCH') {
    return (
      <Alert tone="ok">
        <p>
          <strong>Name check result: match.</strong>
        </p>
        <p>The name matches. We have recorded this result and linked the account.</p>
      </Alert>
    );
  }
  if (state === 'NO_MATCH') {
    return (
      <Alert tone="err" role="alert">
        <p>
          <strong>Name check result: no match.</strong>
        </p>
        <p>The name you entered does not match the name held by that bank. We have recorded this result and have not linked the account. Please correct the details and check again.</p>
      </Alert>
    );
  }
  if (state === 'UNAVAILABLE') {
    return (
      <Alert tone="warn" role="alert">
        <p>
          <strong>We could not complete the name check.</strong>
        </p>
        <p>The name check service did not answer. Nothing has been linked. Please try again.</p>
      </Alert>
    );
  }
  return (
    <Alert tone="warn">
      <p>
        <strong>Name check result: close match.</strong>
      </p>
      <p>
        The name you entered is close to, but not exactly, the name held by that bank. Please check the details. We have recorded this result. We link the account only after you confirm or correct the details.
      </p>
    </Alert>
  );
}
