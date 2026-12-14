import { GraphQLError } from 'graphql';
import type { ProductResponse } from '../datasources/products-api.js';
import type { Product, Resolvers } from '../__generated__/resolvers.js';
import { required } from './auth.resolvers.js';

export function toProduct(p: ProductResponse): Product {
  return {
    id: required(p.id, 'id'),
    productCode: required(p.productCode, 'productCode'),
    productType: required(p.productType, 'productType'),
    displayName: required(p.displayName, 'displayName'),
    summaryText: p.summaryText ?? null,
    rateDescription: p.rateDescription ?? null,
    rateBasisPoints: p.rateBasisPoints ?? null,
    accessTermsText: p.accessTermsText ?? null,
    isActive: required(p.isActive, 'isActive'),
    effectiveFrom: p.effectiveFrom ?? null,
    effectiveTo: p.effectiveTo ?? null,
  };
}

export function isNotFound(err: unknown): boolean {
  return err instanceof GraphQLError && err.extensions.code === 'NOT_FOUND';
}

export const productsResolvers: Resolvers = {
  Query: {
    products: async (_root, { type, page, size }, { dataSources, loaders }) => {
      const res = await dataSources.products.list({ type, page, size });
      const items = res.items ?? [];
      // Prime the loader so a product resolved later in the same request costs no extra backend call.
      for (const item of items) if (item.id) loaders.productsById.prime(item.id, item);
      return {
        items: items.map(toProduct),
        page: required(res.page, 'page'),
        pageSize: required(res.pageSize, 'pageSize'),
        totalCount: required(res.totalCount, 'totalCount'),
      };
    },
    product: async (_root, { id }, { dataSources }) => {
      try {
        return toProduct(await dataSources.products.getOne(id));
      } catch (err) {
        if (isNotFound(err)) return null;
        throw err;
      }
    },
    eligibilityRequirements: async (_root, { productId }, { dataSources }) => {
      // Nullable field: when the rules engine times out the backend answers 503, this throws, and GraphQL nulls
      // just this field and reports the error.
      const r = await dataSources.products.eligibilityRequirements(productId);
      return {
        productId: required(r.productId, 'productId'),
        rulesetVersionLabel: required(r.rulesetVersionLabel, 'rulesetVersionLabel'),
        questions: (r.questions ?? []).map((q) => ({
          questionCode: required(q.questionCode, 'questionCode'),
          prompt: required(q.prompt, 'prompt'),
          answerType: required(q.answerType, 'answerType'),
          choices: q.choices ?? [],
          required: q.required ?? false,
        })),
        declarations: (r.declarations ?? []).map((d) => ({
          declarationType: required(d.declarationType, 'declarationType'),
          declarationVersion: required(d.declarationVersion, 'declarationVersion'),
          text: required(d.text, 'text'),
        })),
        sourceOfFundsCategories: r.sourceOfFundsCategories ?? [],
        supportNeedCategories: r.supportNeedCategories ?? [],
      };
    },
  },
};
