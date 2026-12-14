import type { Decision, Resolvers } from '../__generated__/resolvers.js';
import type { DecisionResponse } from '../datasources/decisions-api.js';
import { toApplication } from './applications.resolvers.js';
import { required } from './auth.resolvers.js';
import { toCase } from './referrals.resolvers.js';
import { isNotFound } from './products.resolvers.js';

export function toDecision(d: DecisionResponse): Decision {
  return {
    id: required(d.id, 'id'),
    applicationId: required(d.applicationId, 'applicationId'),
    referralCaseId: d.referralCaseId ?? null,
    decisionSource: d.decisionSource ?? null,
    analystId: d.analystId ?? null,
    outcome: required(d.outcome, 'outcome'),
    decidedAt: required(d.decidedAt, 'decidedAt'),
    basicAccountOffered: required(d.basicAccountOffered, 'basicAccountOffered'),
    declineReasons: (d.declineReasons ?? []).map((r) => ({
      id: required(r.id, 'id'),
      reasonText: required(r.reasonText, 'reasonText'),
      displayOrder: required(r.displayOrder, 'displayOrder'),
      reasonCode: r.reasonCode ?? null,
    })),
    basicAccountOffer: d.basicAccountOffer
      ? {
          id: required(d.basicAccountOffer.id, 'id'),
          basicProductId: required(d.basicAccountOffer.basicProductId, 'basicProductId'),
          offerStatus: required(d.basicAccountOffer.offerStatus, 'offerStatus'),
          offeredAt: required(d.basicAccountOffer.offeredAt, 'offeredAt'),
          respondedAt: d.basicAccountOffer.respondedAt ?? null,
        }
      : null,
    vulnerabilityReviewId: d.vulnerabilityReviewId ?? null,
  };
}

export const decisionsResolvers: Resolvers = {
  Query: {
    decisions: async (_root, { applicationId, page, size }, { dataSources }) => {
      const res = await dataSources.decisions.list(applicationId, { page, size });
      return {
        items: (res.items ?? []).map(toDecision),
        page: required(res.page, 'page'),
        pageSize: required(res.pageSize, 'pageSize'),
        totalCount: required(res.totalCount, 'totalCount'),
      };
    },
    decision: async (_root, { id }, { loaders }) => {
      try {
        const found = await loaders.decisionsById.load(id);
        return found ? toDecision(found) : null;
      } catch (err) {
        if (isNotFound(err)) return null;
        throw err;
      }
    },
  },
  Mutation: {
    decideReferral: async (_root, { input }, { dataSources }) => {
      const res = await dataSources.decisions.decide(
        input.caseId,
        {
          outcome: input.outcome,
          caseVersion: input.caseVersion,
          ...(input.declineReasons
            ? {
                declineReasons: input.declineReasons.map((r) => ({
                  reasonText: r.reasonText,
                  ...(r.reasonCode ? { reasonCode: r.reasonCode } : {}),
                })),
              }
            : {}),
          ...(input.vulnerabilityReviewId ? { vulnerabilityReviewId: input.vulnerabilityReviewId } : {}),
          ...(input.decisionEvidence ? { decisionEvidence: input.decisionEvidence } : {}),
        },
        input.idempotencyKey,
      );
      return {
        decision: toDecision(required(res.decision, 'decision')),
        application: toApplication(required(res.application, 'application')),
        case: toCase(required(res.case, 'case')),
      };
    },
  },
};
