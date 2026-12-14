import type { ReactNode } from 'react';
import { Alert, Card } from '../ui';

export interface Reason {
  id: string;
  reasonText: string;
}

/** Wireframe 05 Part A decline. Reasons are backend text rendered as plain text (React escapes it; never inner HTML). */
export function DeclinedCard({ productName, reasons, children }: { productName: string; reasons: Reason[]; children?: ReactNode }) {
  return (
    <Card aria-labelledby="dec-h">
      <h2 id="dec-h">Our decision</h2>
      <Alert tone="err">
        <p>
          <strong>We are sorry. We cannot open an {productName} for you at this time.</strong>
        </p>
      </Alert>
      <h3>Why</h3>
      <ul>
        {reasons.map((r) => (
          <li key={r.id}>{r.reasonText}</li>
        ))}
      </ul>
      <p className="hint">The reasons are written in plain language. They are never based on a support need you told us about.</p>
      {children}
    </Card>
  );
}
