import { GraphQLError } from 'graphql';
import type { GateCode, Resolvers } from '../__generated__/resolvers.js';
import { required } from './auth.resolvers.js';
import { toReceipt } from './identity.resolvers.js';
import { isNotFound } from './products.resolvers.js';

const GATE_CODES: ReadonlySet<string> = new Set<GateCode>([
  'IDENTITY_PASSED',
  'SANCTIONS_PASSED',
  'REFERRAL_RESOLVED',
  'CURRENT_TERMS_ACCEPTED',
  'ALL_DISCLOSURES_EVIDENCED',
  'COP_RECORDED_WHERE_LINKED',
]);

function failingGatesOf(err: unknown): GateCode[] | null {
  if (!(err instanceof GraphQLError)) return null;
  if (err.extensions.backendCode !== 'GATE_NOT_PASSED') return null;
  const gates = err.extensions.failingGates;
  if (!Array.isArray(gates)) return [];
  return gates.filter((g): g is GateCode => typeof g === 'string' && GATE_CODES.has(g));
}

export const accountsResolvers: Resolvers = {
  Query: {
    openingReadiness: async (_root, { applicationId }, { dataSources }) => {
      const r = await dataSources.accounts.readiness(applicationId);
      return {
        applicationId: required(r.applicationId, 'applicationId'),
        lifecycleState: required(r.lifecycleState, 'lifecycleState'),
        gates: (r.gates ?? []).map((g) => ({
          gate: required(g.gate, 'gate'),
          passed: required(g.passed, 'passed'),
          reason: g.reason ?? null,
        })),
        openingAllowed: required(r.openingAllowed, 'openingAllowed'),
      };
    },
    account: async (_root, { applicationId }, { dataSources }) => {
      try {
        const a = await dataSources.accounts.forApplication(applicationId);
        return {
          id: required(a.id, 'id'),
          applicationId: required(a.applicationId, 'applicationId'),
          productId: required(a.productId, 'productId'),
          accountStatus: required(a.accountStatus, 'accountStatus'),
          openedAt: required(a.openedAt, 'openedAt'),
          identifiers: (a.identifiers ?? []).map((i) => ({
            id: required(i.id, 'id'),
            identifierType: required(i.identifierType, 'identifierType'),
            maskedValue: required(i.maskedValue, 'maskedValue'),
            identifierStatus: required(i.identifierStatus, 'identifierStatus'),
            issuedAt: required(i.issuedAt, 'issuedAt'),
          })),
        };
      } catch (err) {
        if (isNotFound(err)) return null;
        throw err;
      }
    },
  },
  Mutation: {
    /** A failed gate is data, not an error: the payload lists the gates and nothing was created. */
    requestAccountOpening: async (_root, { input }, { dataSources }) => {
      try {
        const receipt = await dataSources.accounts.requestOpening(
          input.applicationId,
          input.applicationVersion,
          input.idempotencyKey,
        );
        return { receipt: toReceipt(receipt), failingGates: [] };
      } catch (err) {
        const gates = failingGatesOf(err);
        if (gates) return { receipt: null, failingGates: gates };
        throw err;
      }
    },
  },
};
