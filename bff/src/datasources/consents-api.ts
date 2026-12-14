import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type AcceptTermsRequest = components['schemas']['AcceptTermsRequest'];
export type ConsentRecordResponse = components['schemas']['ConsentRecordResponse'];

export class ConsentsApi extends BaseApi {
  accept(applicationId: string, body: AcceptTermsRequest, idempotencyKey: string): Promise<ConsentRecordResponse> {
    return this.post<ConsentRecordResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/consents`, {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }
}
