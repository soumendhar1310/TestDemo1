import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type PayeeResponse = components['schemas']['PayeeResponse'];
export type PayeePageResponse = components['schemas']['PageResponsePayeeResponse'];
export type SubmitPayeeRequest = components['schemas']['SubmitPayeeRequest'];
export type SubmitPayeeResponse = components['schemas']['SubmitPayeeResponse'];

export class PayeesApi extends BaseApi {
  list(applicationId: string): Promise<PayeePageResponse> {
    return this.get<PayeePageResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/payees`);
  }

  /** Batch lookup for the DataLoader: one call per application, unknown ids omitted. */
  listByIds(applicationId: string, ids: readonly string[]): Promise<PayeePageResponse> {
    return this.get<PayeePageResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/payees`, {
      params: { ids: ids.join(',') },
    });
  }

  submit(applicationId: string, body: SubmitPayeeRequest, idempotencyKey: string): Promise<SubmitPayeeResponse> {
    return this.post<SubmitPayeeResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/payees`, {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }
}
