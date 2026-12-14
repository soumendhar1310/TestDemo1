import { Badge, Card } from '../ui';
import { statusBadge } from '../applications/status';

const RESULT_LABEL: Record<string, string> = {
  PENDING: 'In progress',
  PASSED: 'Verified',
  FAILED: 'Could not be confirmed',
  UNAVAILABLE: 'Not available, try again or use a document',
};

const DOCUMENT_LABEL: Record<string, string> = { PASSPORT: 'Passport', DRIVING_LICENCE: 'Driving licence' };
const VALIDATION_LABEL: Record<string, string> = { RECEIVED: 'not yet accepted', ACCEPTED: 'accepted', REJECTED: 'not accepted' };

export interface IdentityStatusView {
  state: string;
  passcodeSet: boolean;
  biometric: string | null;
  verification: string | null;
  document: { documentType: string; validationStatus: string } | null;
}

/** Wireframe 03 right column: "Your identity status". */
export function IdentityStatusCard({ view }: { view: IdentityStatusView }) {
  const badge = statusBadge(view.state);
  const biometric = view.biometric === 'ENROLLED' ? 'Enrolment requested' : view.biometric === 'NOT_ENROLLED' || view.biometric === 'REVOKED' ? 'Not set up' : 'Not chosen yet';
  const phone = view.verification ? (RESULT_LABEL[view.verification] ?? view.verification) : 'Not started';
  const doc = view.document ? `${DOCUMENT_LABEL[view.document.documentType] ?? view.document.documentType}, ${VALIDATION_LABEL[view.document.validationStatus] ?? 'received'}` : 'None submitted';
  return (
    <Card tint aria-labelledby="stat-h">
      <h2 id="stat-h" className="text-[22px]">
        Your identity status
      </h2>
      <dl className="m-0 grid grid-cols-[120px_1fr] gap-x-4 gap-y-2">
        <dt className="font-bold text-muted">Application</dt>
        <dd className="m-0">
          <Badge tone={badge.tone}>{badge.label}</Badge>
        </dd>
        <dt className="font-bold text-muted">Sign-in</dt>
        <dd className="m-0">Complete</dd>
        <dt className="font-bold text-muted">Passcode</dt>
        <dd className="m-0">{view.passcodeSet ? 'Complete' : 'Not set yet'}</dd>
        <dt className="font-bold text-muted">Biometric</dt>
        <dd className="m-0">{biometric}</dd>
        <dt className="font-bold text-muted">Phone check</dt>
        <dd className="m-0">{phone}</dd>
        <dt className="font-bold text-muted">Document</dt>
        <dd className="m-0">{doc}</dd>
      </dl>
      <p className="hint mt-3">We will show a clear result once it is available. We will not guess.</p>
    </Card>
  );
}
