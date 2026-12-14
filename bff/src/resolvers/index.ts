import type { Resolvers } from '../__generated__/resolvers.js';
import { applicationsResolvers } from './applications.resolvers.js';
import { authResolvers } from './auth.resolvers.js';
import { identityResolvers } from './identity.resolvers.js';
import { productsResolvers } from './products.resolvers.js';
import { statusResolvers } from './status.resolvers.js';
import { accountsResolvers } from './accounts.resolvers.js';
import { decisionsResolvers } from './decisions.resolvers.js';
import { payeesResolvers } from './payees.resolvers.js';
import { referralsResolvers } from './referrals.resolvers.js';
import { termsResolvers } from './terms.resolvers.js';

/** Merges the per-domain resolver maps. Add a domain by importing its map here. */
export function buildResolvers(): Resolvers {
  const parts: Resolvers[] = [authResolvers, productsResolvers, applicationsResolvers, identityResolvers, statusResolvers,
    referralsResolvers, decisionsResolvers, termsResolvers, payeesResolvers, accountsResolvers];
  const merged: Resolvers = {};
  for (const part of parts) {
    for (const [key, value] of Object.entries(part)) {
      const typeKey = key as keyof Resolvers;
      const existing = merged[typeKey];
      (merged as Record<string, unknown>)[typeKey] =
        existing && typeof existing === 'object' && typeof value === 'object' ? { ...existing, ...value } : value;
    }
  }
  return merged;
}
