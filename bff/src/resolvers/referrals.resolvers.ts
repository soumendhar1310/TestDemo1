import type {
  AgentRun,
  ReferralAssignment,
  ReferralCase,
  ReferralCaseDetail,
  Resolvers,
  RiskAssessment,
  ScreeningEvidence,
  ScreeningResult,
  VulnerabilityReview,
} from '../__generated__/resolvers.js';
import type {
  AgentRunResponse,
  ReferralCaseDetailResponse,
  ReferralCaseSummaryResponse,
  ScreeningEvidenceResponse,
  VulnerabilityReviewResponse,
} from '../datasources/referrals-api.js';
import { isNotFound } from './products.resolvers.js';
import { toApplication } from './applications.resolvers.js';
import { required } from './auth.resolvers.js';
import { toDecision } from './decisions.resolvers.js';
import { toDetailsEligibility, toMarkerOut } from './applications.resolvers.js';
import { toVerification } from './identity.resolvers.js';

/** The application is resolved by the `ReferralCase.application` field resolver through the loader. */
export function toCase(c: ReferralCaseSummaryResponse): Omit<ReferralCase, 'application'> {
  return {
    id: required(c.id, 'id'),
    caseReference: required(c.caseReference, 'caseReference'),
    applicationId: required(c.applicationId, 'applicationId'),
    trigger: required(c.trigger, 'trigger'),
    caseStatus: required(c.caseStatus, 'caseStatus'),
    decisionTargetAt: required(c.decisionTargetAt, 'decisionTargetAt'),
    currentAnalystId: c.currentAnalystId ?? null,
    consentedVulnerabilityMarker: required(c.consentedVulnerabilityMarker, 'consentedVulnerabilityMarker'),
    createdAt: c.createdAt ?? null,
    version: required(c.version, 'version'),
  };
}

function toAssignment(a: NonNullable<ReferralCaseDetailResponse['assignments']>[number]): ReferralAssignment {
  return {
    id: required(a.id, 'id'),
    analystId: required(a.analystId, 'analystId'),
    analystDisplayName: a.analystDisplayName ?? null,
    assignedAt: required(a.assignedAt, 'assignedAt'),
    unassignedAt: a.unassignedAt ?? null,
    assignedBy: required(a.assignedBy, 'assignedBy'),
    assignmentReason: a.assignmentReason ?? null,
  };
}

function toReview(r: VulnerabilityReviewResponse): VulnerabilityReview {
  return {
    id: required(r.id, 'id'),
    vulnerabilityMarkerId: required(r.vulnerabilityMarkerId, 'vulnerabilityMarkerId'),
    applicationId: required(r.applicationId, 'applicationId'),
    referralCaseId: r.referralCaseId ?? null,
    analystId: required(r.analystId, 'analystId'),
    reviewedAt: required(r.reviewedAt, 'reviewedAt'),
    reviewOutcome: required(r.reviewOutcome, 'reviewOutcome'),
    reviewNote: r.reviewNote ?? null,
  };
}

function toResult(r: NonNullable<ScreeningEvidenceResponse['results']>[number]): ScreeningResult {
  return {
    id: required(r.id, 'id'),
    screeningType: required(r.screeningType, 'screeningType'),
    matchOutcome: required(r.matchOutcome, 'matchOutcome'),
    resultStatus: required(r.resultStatus, 'resultStatus'),
    providerReference: r.providerReference ?? null,
    screenedAt: required(r.screenedAt, 'screenedAt'),
  };
}

function toRisk(r: NonNullable<ScreeningEvidenceResponse['risk']>): RiskAssessment {
  return {
    id: required(r.id, 'id'),
    riskRating: required(r.riskRating, 'riskRating'),
    riskScore: r.riskScore ?? null,
    requiresEdd: required(r.requiresEdd, 'requiresEdd'),
    assessedAt: required(r.assessedAt, 'assessedAt'),
  };
}

function toEvidence(e: ScreeningEvidenceResponse): ScreeningEvidence {
  return {
    applicationId: required(e.applicationId, 'applicationId'),
    results: (e.results ?? []).map(toResult),
    risk: e.risk ? toRisk(e.risk) : null,
    screeningCompletedAt: e.screeningCompletedAt ?? null,
  };
}

/** `screening` is left out: it has its own field resolver and its own backend call. */
type DetailParent = Omit<ReferralCaseDetail, 'screening' | 'case' | 'application' | 'decisions'> & {
  case: Omit<ReferralCase, 'application'>;
  application: ReturnType<typeof toApplication>;
  decisions: ReturnType<typeof toDecision>[];
};

export function toDetail(d: ReferralCaseDetailResponse): DetailParent {
  return {
    case: toCase(required(d.case, 'case')),
    application: toApplication(required(d.application, 'application')),
    identity: d.identity ? toVerification(d.identity) : null,
    eligibility: d.eligibility ? toDetailsEligibility(d.eligibility) : null,
    assignments: (d.assignments ?? []).map(toAssignment),
    supportNeeds: (d.supportNeeds ?? []).map(toMarkerOut),
    vulnerabilityReviews: (d.vulnerabilityReviews ?? []).map(toReview),
    decisions: (d.decisions ?? []).map(toDecision),
    caseManagementReference: d.caseManagementReference ?? null,
  };
}

function toAgentRun(r: AgentRunResponse): AgentRun {
  return {
    id: required(r.id, 'id'),
    applicationId: required(r.applicationId, 'applicationId'),
    agentType: required(r.agentType, 'agentType'),
    runStatus: required(r.runStatus, 'runStatus'),
    startedAt: required(r.startedAt, 'startedAt'),
    completedAt: r.completedAt ?? null,
    inputReference: required(r.inputReference, 'inputReference'),
    citedSource: r.citedSource ?? null,
    outputText: required(r.outputText, 'outputText'),
    advisoryOnly: required(r.advisoryOnly, 'advisoryOnly'),
  };
}

export const referralsResolvers: Resolvers = {
  ReferralCase: {
    application: async (c, _args, { loaders }) => {
      const found = await loaders.applicationsById.load(c.applicationId);
      return found ? toApplication(found) : null;
    },
  },
  ReferralCaseDetail: {
    /** A separate backend call: if it fails, only this field is null and the error is reported. */
    screening: async (detail, _args, { dataSources }) => {
      const evidence = await dataSources.referrals.screening(detail.case.applicationId);
      return toEvidence(evidence);
    },
  },
  Query: {
    referralQueue: async (_root, args, { dataSources }) => {
      const page = await dataSources.referrals.list(args);
      return {
        items: (page.items ?? []).map(toCase),
        page: required(page.page, 'page'),
        pageSize: required(page.pageSize, 'pageSize'),
        totalCount: required(page.totalCount, 'totalCount'),
      };
    },
    referralCase: async (_root, { id }, { dataSources }) => {
      try {
        return toDetail(await dataSources.referrals.detail(id));
      } catch (err) {
        if (isNotFound(err)) return null;
        throw err;
      }
    },
  },
  Mutation: {
    assignReferralCase: async (_root, { input }, { dataSources }) => ({
      detail: toDetail(
        await dataSources.referrals.assign(input.caseId, {
          analystId: input.analystId,
          caseVersion: input.caseVersion,
          ...(input.assignmentReason ? { assignmentReason: input.assignmentReason } : {}),
        }),
      ),
    }),
    recordVulnerabilityReview: async (_root, { input }, { dataSources }) => ({
      review: toReview(
        await dataSources.referrals.recordReview(input.caseId, {
          vulnerabilityMarkerId: input.vulnerabilityMarkerId,
          reviewOutcome: input.reviewOutcome,
          ...(input.reviewNote ? { reviewNote: input.reviewNote } : {}),
        }),
      ),
    }),
    runAdvisoryAgent: async (_root, { input }, { dataSources }) => ({
      run: toAgentRun(
        await dataSources.referrals.runAgent(input.applicationId, {
          agentType: input.agentType,
          ...(input.caseId ? { caseId: input.caseId } : {}),
          ...(input.question ? { question: input.question } : {}),
        }),
      ),
    }),
  },
};
