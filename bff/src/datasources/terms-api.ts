import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type CurrentTermsResponse = components['schemas']['CurrentTermsResponse'];

export class TermsApi extends BaseApi {
  current(productId: string): Promise<CurrentTermsResponse> {
    return this.get<CurrentTermsResponse>(`api/v1/products/${encodeURIComponent(productId)}/current-terms`);
  }
}
