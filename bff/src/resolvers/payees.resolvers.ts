import type { FundingSource, Payee, Resolvers } from '../__generated__/resolvers.js';
import type { PayeeResponse } from '../datasources/payees-api.js';
import type { FundingSourceResponse } from '../datasources/funding-api.js';
import { required } from './auth.resolvers.js';

export function toPayee(p: PayeeResponse): Payee {
  const r = p.copResult;
  return {
    id: required(p.id, 'id'),
    applicationId: required(p.applicationId, 'applicationId'),
    payeeName: required(p.payeeName, 'payeeName'),
    maskedAccountValue: required(p.maskedAccountValue, 'maskedAccountValue'),
    payeeStatus: required(p.payeeStatus, 'payeeStatus'),
    suppliedAt: required(p.suppliedAt, 'suppliedAt'),
    linked: required(p.linked, 'linked'),
    linkedAt: p.linkedAt ?? null,
    copResult: r
      ? {
          id: required(r.id, 'id'),
          payeeId: required(r.payeeId, 'payeeId'),
          resultStatus: required(r.resultStatus, 'resultStatus'),
          matchClassification: required(r.matchClassification, 'matchClassification'),
          returnedAt: required(r.returnedAt, 'returnedAt'),
          providerReference: r.providerReference ?? null,
        }
      : null,
  };
}

function toFunding(f: FundingSourceResponse): FundingSource {
  return {
    id: required(f.id, 'id'),
    applicationId: required(f.applicationId, 'applicationId'),
    amountMinor: required(f.amountMinor, 'amountMinor'),
    currencyCode: required(f.currencyCode, 'currencyCode'),
    paymentReference: f.paymentReference ?? null,
    fundingStatus: required(f.fundingStatus, 'fundingStatus'),
    suppliedAt: required(f.suppliedAt, 'suppliedAt'),
    confirmedAt: f.confirmedAt ?? null,
  };
}

export const payeesResolvers: Resolvers = {
  Query: {
    /** The list gives ids; each payee is then read through the batching loader (one `?ids=` call per application). */
    payees: async (_root, { applicationId }, { dataSources, loaders }) => {
      const page = await dataSources.payees.list(applicationId);
      const ids = (page.items ?? []).map((p) => required(p.id, 'id'));
      for (const item of page.items ?? []) {
        loaders.payeesById.prime(`${applicationId}:${required(item.id, 'id')}`, item);
      }
      const loaded = await Promise.all(ids.map((id) => loaders.payeesById.load(`${applicationId}:${id}`)));
      return loaded.flatMap((p) => (p ? [toPayee(p)] : []));
    },
  },
  Mutation: {
    submitPayee: async (_root, { input }, { dataSources }) => {
      const res = await dataSources.payees.submit(
        input.applicationId,
        { payeeName: input.payeeName, accountValue: input.accountValue },
        input.idempotencyKey,
      );
      return { payee: toPayee(required(res.payee, 'payee')), linked: required(res.linked, 'linked') };
    },
    submitFunding: async (_root, { input }, { dataSources }) => ({
      funding: toFunding(
        await dataSources.funding.submit(
          input.applicationId,
          {
            amountMinor: input.amountMinor,
            currencyCode: input.currencyCode,
            ...(input.paymentReference ? { paymentReference: input.paymentReference } : {}),
          },
          input.idempotencyKey,
        ),
      ),
    }),
  },
};
