import { useState } from 'react';
import { Badge, Card, cn } from '../ui';

export interface TermsView {
  versionNumber: string;
  effectiveFrom: string;
  termsArtifactReference: string;
  disclosures: { disclosureVersionId: string; disclosureKind: string; title: string; versionLabel: string; displayOrder: number }[];
}

function formatFrom(iso: string): string {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleDateString('en-GB', { day: 'numeric', month: 'long' });
}

/** Wireframe 06 card 1: key facts, Consumer Duty information and the acceptance checkbox. */
export function TermsCard({
  productName,
  terms,
  rate,
  access,
  accepted,
  onAccept,
  locked,
}: {
  productName: string;
  terms: TermsView;
  rate?: string | null;
  access?: string | null;
  accepted: boolean;
  onAccept: (v: boolean) => void;
  locked: boolean;
}) {
  const [large, setLarge] = useState(false);
  const version = terms.versionNumber.replace(/^v/i, '');
  const label = `${productName} terms, version ${version}`;
  const duty = terms.disclosures.filter((d) => d.disclosureKind === 'CONSUMER_DUTY').sort((a, b) => a.displayOrder - b.displayOrder);
  return (
    <Card aria-labelledby="terms-h">
      <h2 id="terms-h">1. Terms and important information</h2>
      <p>
        <Badge tone="info">{label}</Badge> &nbsp; in force from {formatFrom(terms.effectiveFrom)}
      </p>
      <table className="w-full border-collapse bg-white">
        <caption className="pb-2.5 text-left text-lg font-bold">Key facts</caption>
        <tbody>
          {rate && (
            <tr>
              <th scope="row" className="bg-neutral-soft p-3 text-left text-[15px]">Interest rate</th>
              <td className="border-b border-line p-3">{rate}</td>
            </tr>
          )}
          {access && (
            <tr>
              <th scope="row" className="bg-neutral-soft p-3 text-left text-[15px]">Getting your money</th>
              <td className="border-b border-line p-3">{access}</td>
            </tr>
          )}
        </tbody>
      </table>
      <h3 className="mt-5">Consumer Duty information</h3>
      <ul className="m-0 list-none p-0">
        {duty.map((d) => (
          <li key={d.disclosureVersionId} className="border-b border-line py-3 last:border-b-0">
            <strong>{d.title}.</strong> Version {d.versionLabel}.
          </li>
        ))}
      </ul>
      <p className="mt-3">
        <a
          className="link"
          href="#full-terms"
          onClick={(e) => {
            e.preventDefault();
            setLarge((v) => !v);
          }}
        >
          Read the full terms in large print
        </a>
      </p>
      {large && (
        <p className="text-2xl" id="full-terms">
          Full terms document: {terms.termsArtifactReference}
        </p>
      )}
      <div className={cn('mt-4 flex items-start gap-3.5 rounded-lg border-2 p-4', accepted ? 'border-primary bg-primary-soft' : 'border-line bg-white')}>
        <input id="accept" type="checkbox" className="mt-1 h-6 w-6 flex-none accent-primary" checked={accepted} disabled={locked} onChange={(e) => onAccept(e.target.checked)} />
        <label htmlFor="accept" className="m-0 font-normal">
          <strong className="block">I have read and I accept the {label}</strong>
          We record this version, the date and time you accepted, and the result.
        </label>
      </div>
    </Card>
  );
}
