import { Alert, PageHeading } from '../components/ui';

/** Temporary body for a route whose page is built by a later task; that task replaces the route element. */
export function RoutePendingPage({ name }: { name: string }) {
  return (
    <>
      <PageHeading title={name} />
      <Alert tone="info">
        <p>This page is not available yet.</p>
      </Alert>
    </>
  );
}
