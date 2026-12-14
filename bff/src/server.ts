import { readdirSync, readFileSync } from 'node:fs';
import path from 'node:path';
import { ApolloServer, type ApolloServerPlugin } from '@apollo/server';
import { ApolloServerPluginLandingPageDisabled } from '@apollo/server/plugin/disabled';
import { ApolloServerPluginLandingPageLocalDefault } from '@apollo/server/plugin/landingPage/default';
import { makeExecutableSchema } from '@graphql-tools/schema';
import type { GraphQLFormattedError, GraphQLSchema } from 'graphql';
import type { Config } from './config.js';
import type { GraphQLContext } from './context.js';
import { GENERIC_SERVER_MESSAGE, INTERNAL_SERVER_ERROR } from './errors.js';
import { depthLimitRule } from './plugins/depth-limit.js';
import { requestLoggingPlugin } from './plugins/request-logging.js';
import { buildResolvers } from './resolvers/index.js';

const SCHEMA_DIR = path.join(import.meta.dirname, 'schema');

/** Reads every SDL file (base first) and builds the executable schema. No side effects beyond reading files. */
export function buildSchema(): GraphQLSchema {
  const files = readdirSync(SCHEMA_DIR)
    .filter((f) => f.endsWith('.graphql'))
    .sort((a, b) => (a === 'base.graphql' ? -1 : b === 'base.graphql' ? 1 : a.localeCompare(b)));
  const typeDefs = files.map((f) => readFileSync(path.join(SCHEMA_DIR, f), 'utf8'));
  return makeExecutableSchema({ typeDefs, resolvers: buildResolvers() });
}

/** 5xx-class errors never leak backend detail or stack traces. */
export function formatError(formatted: GraphQLFormattedError): GraphQLFormattedError {
  if (formatted.extensions?.code === INTERNAL_SERVER_ERROR) {
    const { stacktrace: _stacktrace, ...extensions } = formatted.extensions;
    return { ...formatted, message: GENERIC_SERVER_MESSAGE, extensions };
  }
  return formatted;
}

/** Builds the Apollo server without starting it or opening a port. */
export function buildServer(
  config: Config,
  extraPlugins: ApolloServerPlugin<GraphQLContext>[] = [],
): ApolloServer<GraphQLContext> {
  const nonProduction = !config.isProduction;
  return new ApolloServer<GraphQLContext>({
    schema: buildSchema(),
    csrfPrevention: true,
    allowBatchedHttpRequests: false,
    introspection: nonProduction,
    includeStacktraceInErrorResponses: false,
    validationRules: [depthLimitRule(config.depthLimit)],
    formatError,
    plugins: [
      requestLoggingPlugin(),
      ...extraPlugins,
      nonProduction ? ApolloServerPluginLandingPageLocalDefault({ embed: false }) : ApolloServerPluginLandingPageDisabled(),
    ],
  });
}
