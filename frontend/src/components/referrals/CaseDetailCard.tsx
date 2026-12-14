import type { ReactNode } from 'react';
import { Alert, Badge, Card } from '../ui';
import { CASE_STATUS, formatTarget, TRIGGER_LABEL } from './ReferralQueueTable';

const SUPPORT_LABEL: Record<string, string> = { LARGE_PRINT: 'Large print', EXTRA_DECISION_TIME: 'Extra time', NAMED_CONTACT: 'Named contact' };
const MATCH_LABEL: Record<string, string> = { CLEAR: 'no match', POTENTIAL_MATCH: 'possible match', MATCH: 'match', UNAVAILABLE: 'unavailable' };
const SCREEN_LABEL: Record<string, string> = { SANCTIONS: 'Sanctions', PEP: 'PEP', ADVERSE_MEDIA: 'Adverse media' };
const IDENTITY_LABEL: Record<string, string> = { PASSED: 'confirmed', FAILED: 'not confirmed', PENDING: 'pending', UNAVAILABLE: 'unavailable' };

export interface CaseView {
  case: { caseReference: string; trigger: string; caseStatus: string; decisionTargetAt: string };
  application: { applicationReference: string; product?: { displayName: string } | null };
  identity?: { verificationResult: string } | null;
  supportNeeds: { id: string; supportNeedCategory: string; consented: boolean; revokedAt?: string | null }[];
  screening?: {
    results: { id: string; screeningType: string; matchOutcome: string }[];
    risk?: { riskRating: string } | null;
  } | null;
}

export function evidenceText(view: CaseView): string {
  const parts: string[] = [];
  if (view.identity) parts.push(`Identity result: ${IDENTITY_LABEL[view.identity.verificationResult] ?? view.identity.verificationResult.toLowerCase()}.`);
  if (view.screening?.risk) parts.push(`Risk rating: ${view.screening.risk.riskRating.toLowerCase()}.`);
  for (const r of view.screening?.results ?? []) parts.push(`${SCREEN_LABEL[r.screeningType] ?? r.screeningType}: ${MATCH_LABEL[r.matchOutcome] ?? r.matchOutcome.toLowerCase()}.`);
  return parts.length ? parts.join(' ') : 'No evidence recorded yet.';
}

/** Wireframe 05 Part B case card: key/value rows plus the advisory note passed as children. */
export function CaseDetailCard({ view, children }: { view: CaseView; children?: ReactNode }) {
  const badge = CASE_STATUS[view.case.caseStatus] ?? { label: view.case.caseStatus, tone: 'neutral' as const };
  const active = view.supportNeeds.filter((m) => m.consented && !m.revokedAt);
  const row = (label: string, value: ReactNode) => (
    <>
      <dt className="font-bold text-muted">{label}</dt>
      <dd className="m-0">{value}</dd>
    </>
  );
  return (
    <Card aria-labelledby="cd-h">
      <h2 id="cd-h">Case {view.case.caseReference}</h2>
      <dl className="m-0 grid grid-cols-[210px_1fr] gap-x-4 gap-y-2">
        {row('Application', `${view.application.applicationReference}${view.application.product ? ` · ${view.application.product.displayName}` : ''}`)}
        {row('Case identifier', view.case.caseReference)}
        {row('Referral reason', TRIGGER_LABEL[view.case.trigger] ?? view.case.trigger)}
        {row('Decision target date', `${formatTarget(view.case.decisionTargetAt)} (set when the case was created)`)}
        {row('Status', <Badge tone={badge.tone}>{badge.label}</Badge>)}
        {row('Evidence', evidenceText(view))}
        {row(
          'Support need',
          active.length ? (
            <>
              <Badge tone="info">Consented</Badge> {active.map((m) => SUPPORT_LABEL[m.supportNeedCategory] ?? m.supportNeedCategory).join(', ')}
            </>
          ) : (
            'None recorded'
          ),
        )}
      </dl>
      {children}
    </Card>
  );
}

export function NoCaseAlert() {
  return (
    <Alert tone="err" role="alert">
      <p>
        <strong>We could not find that case.</strong>
      </p>
    </Alert>
  );
}
