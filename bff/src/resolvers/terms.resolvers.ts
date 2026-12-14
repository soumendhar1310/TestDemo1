import type { ConsentRecord, Resolvers } from '../__generated__/resolvers.js';
import type { ConsentRecordResponse } from '../datasources/consents-api.js';
import { required } from './auth.resolvers.js';

function toConsent(c: ConsentRecordResponse): ConsentRecord {
  return {
    id: required(c.id, 'id'),
    applicationId: required(c.applicationId, 'applicationId'),
    termsVersionId: required(c.termsVersionId, 'termsVersionId'),
    consentedAt: required(c.consentedAt, 'consentedAt'),
    termsAccepted: required(c.termsAccepted, 'termsAccepted'),
    marketingOptIn: required(c.marketingOptIn, 'marketingOptIn'),
    channel: c.channel ?? null,
    evidence: (c.evidence ?? []).map((e) => ({
      id: required(e.id, 'id'),
      disclosureVersionId: required(e.disclosureVersionId, 'disclosureVersionId'),
      presentedAt: required(e.presentedAt, 'presentedAt'),
      acceptedAt: e.acceptedAt ?? null,
      acceptanceOutcome: required(e.acceptanceOutcome, 'acceptanceOutcome'),
    })),
  };
}

export const termsResolvers: Resolvers = {
  Query: {
    currentTerms: async (_root, { productId }, { dataSources }) => {
      const t = await dataSources.terms.current(productId);
      return {
        termsVersionId: required(t.termsVersionId, 'termsVersionId'),
        productId: required(t.productId, 'productId'),
        versionNumber: required(t.versionNumber, 'versionNumber'),
        effectiveFrom: required(t.effectiveFrom, 'effectiveFrom'),
        effectiveTo: t.effectiveTo ?? null,
        termsArtifactReference: required(t.termsArtifactReference, 'termsArtifactReference'),
        disclosures: (t.disclosures ?? []).map((d) => ({
          disclosureVersionId: required(d.disclosureVersionId, 'disclosureVersionId'),
          disclosureKind: required(d.disclosureKind, 'disclosureKind'),
          title: required(d.title, 'title'),
          versionLabel: required(d.versionLabel, 'versionLabel'),
          displayOrder: required(d.displayOrder, 'displayOrder'),
          isRequired: required(d.isRequired, 'isRequired'),
          artifactReference: required(d.artifactReference, 'artifactReference'),
        })),
      };
    },
  },
  Mutation: {
    acceptTerms: async (_root, { input }, { dataSources }) => ({
      consent: toConsent(
        await dataSources.consents.accept(
          input.applicationId,
          {
            termsVersionId: input.termsVersionId,
            termsAccepted: input.termsAccepted,
            acceptedDisclosureVersionIds: input.acceptedDisclosureVersionIds,
            marketingOptIn: input.marketingOptIn,
            channel: input.channel,
          },
          input.idempotencyKey,
        ),
      ),
    }),
  },
};
