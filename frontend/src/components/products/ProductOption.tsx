import { Badge, cn } from '../ui';

export interface ProductView {
  id: string;
  productCode: string;
  productType: string;
  displayName: string;
  summaryText?: string | null;
  rateDescription?: string | null;
  accessTermsText?: string | null;
}

export function ProductOption({ product, selected, onSelect }: { product: ProductView; selected: boolean; onSelect: () => void }) {
  const id = `p-${product.productCode.toLowerCase()}`;
  return (
    <div className={cn('mb-3 flex items-start gap-3.5 rounded-lg border-2 p-4', selected ? 'border-primary bg-primary-soft' : 'border-line bg-white')}>
      <input id={id} type="radio" name="product" value={product.id} checked={selected} onChange={onSelect} className="mt-[3px] h-6 w-6 flex-none accent-primary" />
      <label htmlFor={id} className="m-0 font-normal">
        <strong className="block">
          {product.displayName} {selected && <Badge tone="info">Selected</Badge>}
        </strong>
        {product.summaryText} {product.rateDescription && <>Interest {product.rateDescription}.</>}
      </label>
    </div>
  );
}
