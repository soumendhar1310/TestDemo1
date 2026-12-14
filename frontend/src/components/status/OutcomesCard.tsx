import { Badge, Card } from '../ui';

/** Wireframe 05 "All possible outcomes" side card. */
export function OutcomesCard() {
  return (
    <Card aria-labelledby="t-h">
      <h2 id="t-h" className="text-[22px]">
        All possible outcomes
      </h2>
      <ul className="m-0 list-none p-0">
        <li className="flex items-start gap-3 border-b border-line py-3">
          <Badge tone="ok">Approved</Badge>
          <span>Go on to terms and opening.</span>
        </li>
        <li className="flex items-start gap-3 border-b border-line py-3">
          <Badge tone="warn">Manual review</Badge>
          <span>A person decides.</span>
        </li>
        <li className="flex items-start gap-3 py-3">
          <Badge tone="err">Declined</Badge>
          <span>With a clear reason and, if you qualify, a Basic Bank Account offer.</span>
        </li>
      </ul>
    </Card>
  );
}
