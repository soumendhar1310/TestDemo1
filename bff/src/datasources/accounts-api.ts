import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';
import type { WorkItemReceiptResponse } from './identity-api.js';

export type OpeningReadinessResponse = components['schemas']['OpeningReadinessResponse'];
export type AccountResponse = components['schemas']['AccountResponse'];

export class AccountsApi extends BaseApi {
  readiness(applicationId: string): Promise<OpeningReadinessResponse> {
    return this.get<OpeningReadinessResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/opening-readiness`);
  }

  requestOpening(applicationId: string, applicationVersion: number, idempotencyKey: string): Promise<WorkItemReceiptResponse> {
    return this.post<WorkItemReceiptResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/account-opening`, {
      body: { applicationVersion },
      headers: { 'idempotency-key': idempotencyKey },
    });
  }

  forApplication(applicationId: string): Promise<AccountResponse> {
    return this.get<AccountResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/account`);
  }
}
