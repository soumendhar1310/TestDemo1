import { useQuery } from '@apollo/client';
import { describeError } from '../components/applications/errors';
import { ReferralQueueTable } from '../components/referrals/ReferralQueueTable';
import { Alert, Card, PageHeading } from '../components/ui';
import { useAuth } from '../lib/auth-context';
import { ReferralQueueDocument } from '../graphql/referrals';

/** Wireframe 05 Part B: the analyst's referral queue at /analyst/queue. */
export function ReferralQueuePage() {
  const { user } = useAuth();
  const { data, loading, error } = useQuery(ReferralQueueDocument, { fetchPolicy: 'cache-and-network' });
  const page = data?.referralQueue;

  return (
    <>
      <PageHeading eyebrow="Onboarding analyst" title="Referral queue" />
      {error && !page && (
        <Alert tone="err" role="alert">
          <p>
            <strong>{describeError(error).message}</strong>
          </p>
        </Alert>
      )}
      {!page && loading && <p role="status">Loading the referral queue…</p>}
      {page && (
        <Card aria-labelledby="q-h">
          <h2 id="q-h">Referral queue</h2>
          <p className="hint">Open cases are ordered by decision target date, soonest first.</p>
          <ReferralQueueTable rows={page.items} analystId={user?.analystId} />
          <p className="hint mt-2.5">
            Showing {page.items.length} of {page.totalCount} open cases. Page 1 of 1.
          </p>
        </Card>
      )}
    </>
  );
}
