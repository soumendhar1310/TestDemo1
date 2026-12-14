import { GraphQLError } from 'graphql';
import { DateTimeResolver } from 'graphql-scalars';
import type { PrincipalResponse } from '../datasources/auth-api.js';
import { INTERNAL_SERVER_ERROR, GENERIC_SERVER_MESSAGE } from '../errors.js';
import type { Principal, Resolvers } from '../__generated__/resolvers.js';

/** The backend schema marks response fields optional; a missing one is a contract failure, not a value to invent. */
export function required<T>(value: T | undefined | null, field: string): T {
  if (value === undefined || value === null) {
    throw new GraphQLError(GENERIC_SERVER_MESSAGE, {
      extensions: { code: INTERNAL_SERVER_ERROR, reason: `backend response is missing ${field}` },
    });
  }
  return value;
}

export function toPrincipal(p: PrincipalResponse): Principal {
  return {
    userId: required(p.userId, 'userId'),
    loginName: required(p.loginName, 'loginName'),
    displayName: required(p.displayName, 'displayName'),
    principalType: required(p.principalType, 'principalType'),
    roles: p.roles ?? [],
    applicantId: p.applicantId ?? null,
    analystId: p.analystId ?? null,
  };
}

export const authResolvers: Resolvers = {
  DateTime: DateTimeResolver,
  Query: {
    me: async (_root, _args, { dataSources }) => toPrincipal(await dataSources.auth.me()),
  },
  Mutation: {
    login: async (_root, { input }, { dataSources }) => {
      const res = await dataSources.auth.login({ loginName: input.loginName, password: input.password });
      return {
        token: required(res.token, 'token'),
        tokenType: required(res.tokenType, 'tokenType'),
        expiresAt: required(res.expiresAt, 'expiresAt'),
        principal: toPrincipal(required(res.principal, 'principal')),
      };
    },
    logout: async (_root, _args, { dataSources }) => {
      await dataSources.auth.logout();
      return { success: true };
    },
  },
};
