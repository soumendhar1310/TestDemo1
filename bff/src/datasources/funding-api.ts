import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type FundingSourceResponse = components['schemas']['FundingSourceResponse'];
export type SubmitFundingRequest = components['schemas']['SubmitFundingRequest'];

export class FundingApi extends BaseApi {
  submit(applicationId: string, body: SubmitFundingRequest, idempotencyKey: string): Promise<FundingSourceResponse> {
    return this.post<FundingSourceResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/funding`, {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }
}
