import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type ApplicationResponse = components['schemas']['ApplicationResponse'];
export type ApplicationPageResponse = components['schemas']['PageResponseApplicationResponse'];
export type ApplicationDetailsResponse = components['schemas']['ApplicationDetailsResponse'];
export type StartApplicationRequest = components['schemas']['StartApplicationRequest'];
export type StartApplicationResponse = components['schemas']['StartApplicationResponse'];
export type ResumeApplicationRequest = components['schemas']['ResumeApplicationRequest'];
export type SaveDetailsRequest = components['schemas']['SaveDetailsRequest'];
export type SaveDetailsResponse = components['schemas']['SaveDetailsResponse'];
export type RecordSupportNeedRequest = components['schemas']['RecordSupportNeedRequest'];
export type VulnerabilityMarkerResponse = components['schemas']['VulnerabilityMarkerResponse'];

type LifecycleState = components['schemas']['ApplicationResponse']['lifecycleState'];

/** Backend /api/v1/applications calls. One method per backend endpoint; a write passes its own Idempotency-Key. */
export class ApplicationsApi extends BaseApi {
  list(params: { lifecycleState?: LifecycleState | null; page?: number | null; size?: number | null }): Promise<ApplicationPageResponse> {
    const query: Record<string, string> = {};
    if (params.lifecycleState) query.lifecycleState = params.lifecycleState;
    if (params.page !== undefined && params.page !== null) query.page = String(params.page);
    if (params.size !== undefined && params.size !== null) query.size = String(params.size);
    return this.get<ApplicationPageResponse>('api/v1/applications', { params: query });
  }

  /** Batch lookup for the DataLoader: one call, unknown ids omitted. */
  listByIds(ids: readonly string[]): Promise<ApplicationPageResponse> {
    return this.get<ApplicationPageResponse>('api/v1/applications', { params: { ids: ids.join(',') } });
  }

  start(body: StartApplicationRequest, idempotencyKey: string): Promise<StartApplicationResponse> {
    return this.post<StartApplicationResponse>('api/v1/applications', {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }

  resume(body: ResumeApplicationRequest): Promise<StartApplicationResponse> {
    return this.post<StartApplicationResponse>('api/v1/applications/resume', { body });
  }

  details(applicationId: string): Promise<ApplicationDetailsResponse> {
    return this.get<ApplicationDetailsResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/details`);
  }

  saveDetails(applicationId: string, body: SaveDetailsRequest, idempotencyKey: string): Promise<SaveDetailsResponse> {
    return this.put<SaveDetailsResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/details`, {
      body,
      headers: { 'idempotency-key': idempotencyKey },
    });
  }

  recordSupportNeed(applicationId: string, body: RecordSupportNeedRequest): Promise<VulnerabilityMarkerResponse> {
    return this.post<VulnerabilityMarkerResponse>(
      `api/v1/applications/${encodeURIComponent(applicationId)}/support-needs`,
      { body },
    );
  }
}
