import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type DecisionResponse = components['schemas']['DecisionResponse'];
export type DecisionPageResponse = components['schemas']['PageResponseDecisionResponse'];
export type DecideReferralRequest = components['schemas']['DecideReferralRequest'];
export type DecideReferralResponse = components['schemas']['DecideReferralResponse'];

/** Backend decision calls. The decision write carries its own Idempotency-Key. */
export class DecisionsApi extends BaseApi {
  list(applicationId: string, params: { page?: number | null; size?: number | null }): Promise<DecisionPageResponse> {
    const query: Record<string, string> = { applicationId };
    if (params.page !== undefined && params.page !== null) query.page = String(params.page);
    if (params.size !== undefined && params.size !== null) query.size = String(params.size);
    return this.get<DecisionPageResponse>('api/v1/decisions', { params: query });
  }

  /** Batch lookup for the DataLoader: one call, unknown ids omitted. */
  listByIds(ids: readonly string[]): Promise<DecisionPageResponse> {
    return this.get<DecisionPageResponse>('api/v1/decisions', { params: { ids: ids.join(',') } });
  }

  decide(caseId: string, body: DecideReferralRequest, idempotencyKey: string): Promise<DecideReferralResponse> {
    return this.post<DecideReferralResponse>(`api/v1/referrals/${encodeURIComponent(caseId)}/decisions`, {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }
}
