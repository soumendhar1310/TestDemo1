import { ButtonLink, Alert, Card, TextLink } from '../ui';

/** Wireframe 05 Part A: "A person is looking at your application". */
export function ManualReviewCard({ replyBy, onRefresh }: { replyBy: string | null; onRefresh: () => void }) {
  return (
    <Card selected aria-labelledby="rev-h">
      <h2 id="rev-h">A person is looking at your application</h2>
      <Alert tone="warn">
        <p>
          <strong>Status: Manual review</strong>
        </p>
        <p>
          One of our team is reviewing your application.{' '}
          {replyBy ? (
            <>
              We aim to give you an answer by <strong>{replyBy}</strong>.
            </>
          ) : (
            'We will tell you the date we aim to give you an answer by.'
          )}{' '}
          You can ask for more time or a named contact.
        </p>
      </Alert>
      <p>You do not need to do anything. If we need more from you, we will tell you exactly what and why.</p>
      <div className="flex flex-wrap items-center gap-4">
        <button type="button" className="btn bg-surface text-primary" onClick={onRefresh}>
          Refresh status
        </button>
        <TextLink href="#support">Ask for support</TextLink>
      </div>
    </Card>
  );
}

/** Approved: the way on to terms and opening. */
export function ApprovedCard({ applicationId }: { applicationId: string }) {
  return (
    <Card selected aria-labelledby="appr-h">
      <h2 id="appr-h">Your application has been approved</h2>
      <Alert tone="ok">
        <p>
          <strong>Approved</strong>
        </p>
        <p>The next step is to read your terms, add your funding details and open your account.</p>
      </Alert>
      <ButtonLink to={`/apply/${applicationId}/terms`}>Go on to terms and opening</ButtonLink>
    </Card>
  );
}
