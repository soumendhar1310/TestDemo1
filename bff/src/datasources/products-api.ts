import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type ProductResponse = components['schemas']['ProductResponse'];
export type ProductPageResponse = components['schemas']['PageResponseProductResponse'];
export type EligibilityRequirementsResponse = components['schemas']['EligibilityRequirementsResponse'];

type ProductType = NonNullable<ProductResponse['productType']>;

/** Backend /api/v1/products calls. One method per backend endpoint. */
export class ProductsApi extends BaseApi {
  list(params: { type?: ProductType | null; page?: number | null; size?: number | null }): Promise<ProductPageResponse> {
    const query: Record<string, string> = {};
    if (params.type) query.productType = params.type;
    if (params.page !== undefined && params.page !== null) query.page = String(params.page);
    if (params.size !== undefined && params.size !== null) query.size = String(params.size);
    return this.get<ProductPageResponse>('api/v1/products', { params: query });
  }

  /** Batch lookup for the DataLoader: one call, unknown ids omitted. */
  listByIds(ids: readonly string[]): Promise<ProductPageResponse> {
    return this.get<ProductPageResponse>('api/v1/products', { params: { ids: ids.join(',') } });
  }

  getOne(id: string): Promise<ProductResponse> {
    return this.get<ProductResponse>(`api/v1/products/${encodeURIComponent(id)}`);
  }

  eligibilityRequirements(productId: string): Promise<EligibilityRequirementsResponse> {
    return this.get<EligibilityRequirementsResponse>(
      `api/v1/products/${encodeURIComponent(productId)}/eligibility-requirements`,
    );
  }
}
