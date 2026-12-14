import type { Resolvers } from '../__generated__/resolvers.js';
import { required } from './auth.resolvers.js';

/** Progress only: the resolver copies the backend's progress fields and decides nothing. */
export const statusResolvers: Resolvers = {
  Query: {
    applicationStatus: async (_root, { applicationId }, { dataSources }) => {
      const s = await dataSources.identity.status(applicationId);
      return {
        applicationId: required(s.applicationId, 'applicationId'),
        applicationReference: required(s.applicationReference, 'applicationReference'),
        lifecycleState: required(s.lifecycleState, 'lifecycleState'),
        statusLabel: required(s.statusLabel, 'statusLabel'),
        identityProgress: required(s.identityProgress, 'identityProgress'),
        checksProgress: required(s.checksProgress, 'checksProgress'),
        referralOpen: required(s.referralOpen, 'referralOpen'),
        replyBy: s.replyBy ?? null,
        checksDelayed: required(s.checksDelayed, 'checksDelayed'),
        lastUpdatedAt: required(s.lastUpdatedAt, 'lastUpdatedAt'),
      };
    },
  },
};
