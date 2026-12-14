import type { components } from '../__generated__/backend.js';
import { BaseApi } from './base-api.js';

export type ReferralCaseSummaryResponse = components['schemas']['ReferralCaseSummary'];
export type ReferralCasePageResponse = components['schemas']['PageResponseReferralCaseSummary'];
export type ReferralCaseDetailResponse = components['schemas']['ReferralCaseDetailResponse'];
export type ScreeningEvidenceResponse = components['schemas']['ScreeningEvidenceResponse'];
export type AssignReferralRequest = components['schemas']['AssignReferralRequest'];
export type RecordVulnerabilityReviewRequest = components['schemas']['RecordVulnerabilityReviewRequest'];
export type VulnerabilityReviewResponse = components['schemas']['VulnerabilityReviewResponse'];
export type RunAdvisoryAgentRequest = components['schemas']['RunAdvisoryAgentRequest'];
export type AgentRunResponse = components['schemas']['AgentRunResponse'];

type CaseStatus = ReferralCaseSummaryResponse['caseStatus'];
type Trigger = ReferralCaseSummaryResponse['trigger'];

/** Backend referral queue, case detail, assignment, review and advisory agent calls. */
export class ReferralsApi extends BaseApi {
  list(params: {
    status?: CaseStatus | null;
    trigger?: Trigger | null;
    assignedToMe?: boolean | null;
    page?: number | null;
    size?: number | null;
  }): Promise<ReferralCasePageResponse> {
    const query: Record<string, string> = {};
    if (params.status) query.status = params.status;
    if (params.trigger) query.trigger = params.trigger;
    if (params.assignedToMe !== undefined && params.assignedToMe !== null) query.assignedToMe = String(params.assignedToMe);
    if (params.page !== undefined && params.page !== null) query.page = String(params.page);
    if (params.size !== undefined && params.size !== null) query.size = String(params.size);
    return this.get<ReferralCasePageResponse>('api/v1/referrals', { params: query });
  }

  detail(caseId: string): Promise<ReferralCaseDetailResponse> {
    return this.get<ReferralCaseDetailResponse>(`api/v1/referrals/${encodeURIComponent(caseId)}`);
  }

  /** Analyst-only evidence, a separate call so a failure nulls one field. */
  screening(applicationId: string): Promise<ScreeningEvidenceResponse> {
    return this.get<ScreeningEvidenceResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/screening`);
  }

  assign(caseId: string, body: AssignReferralRequest): Promise<ReferralCaseDetailResponse> {
    return this.post<ReferralCaseDetailResponse>(`api/v1/referrals/${encodeURIComponent(caseId)}/assignments`, { body });
  }

  recordReview(caseId: string, body: RecordVulnerabilityReviewRequest): Promise<VulnerabilityReviewResponse> {
    return this.post<VulnerabilityReviewResponse>(`api/v1/referrals/${encodeURIComponent(caseId)}/vulnerability-reviews`, { body });
  }

  runAgent(applicationId: string, body: RunAdvisoryAgentRequest): Promise<AgentRunResponse> {
    return this.post<AgentRunResponse>(`api/v1/applications/${encodeURIComponent(applicationId)}/agent-runs`, { body });
  }
}
