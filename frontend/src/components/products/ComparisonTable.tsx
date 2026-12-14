import { Card } from '../ui';
import type { ProductView } from './ProductOption';

// Copy the catalogue does not carry, keyed by product type (wireframe 01).
const PAY_IN: Record<string, string> = {
  CURRENT: 'Salary, transfers and card payments',
  SAVINGS: 'Bank transfers from your own bank account',
};
const GOOD_FOR: Record<string, string> = {
  CURRENT: 'Everyday spending',
  SAVINGS: 'Building up savings',
};

export function ComparisonTable({ products }: { products: ProductView[] }) {
  const row = (label: string, cell: (p: ProductView) => string) => (
    <tr>
      <th scope="row" className="border-b border-line px-3.5 py-3 text-left align-top">
        {label}
      </th>
      {products.map((p) => (
        <td key={p.id} className="border-b border-line px-3.5 py-3 text-left align-top">
          {cell(p)}
        </td>
      ))}
    </tr>
  );
  return (
    <Card id="compare" aria-labelledby="compare-h">
      <h2 id="compare-h">Rates and access at a glance</h2>
      <table className="w-full border-collapse bg-white">
        <caption className="pb-2.5 text-left text-lg font-bold">Comparison of current and savings accounts.</caption>
        <thead>
          <tr className="bg-neutral-soft text-[15px]">
            <th scope="col" className="px-3.5 py-3 text-left">
              What you get
            </th>
            {products.map((p) => (
              <th key={p.id} scope="col" className="px-3.5 py-3 text-left">
                {p.displayName}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {row('Interest rate', (p) => p.rateDescription ?? 'Not applicable')}
          {row('How you get to your money', (p) => p.accessTermsText ?? '')}
          {row('Paying money in', (p) => PAY_IN[p.productType] ?? '')}
          {row('Monthly fee', () => 'No monthly fee')}
          {row('Good for', (p) => GOOD_FOR[p.productType] ?? '')}
        </tbody>
      </table>
      <p className="hint mt-3">Rates can change. The full terms and Consumer Duty disclosures are shown again, in full, before you accept anything at the end.</p>
    </Card>
  );
}
