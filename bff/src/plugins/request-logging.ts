import type { ApolloServerPlugin } from '@apollo/server';
import type { GraphQLContext } from '../context.js';

/** One log line per operation: name, type, duration, error codes, correlation id. Never variables or tokens. */
export function requestLoggingPlugin(): ApolloServerPlugin<GraphQLContext> {
  return {
    async requestDidStart() {
      const started = process.hrtime.bigint();
      return {
        async willSendResponse({ request, operation, errors, contextValue }) {
          const durationMs = Number(process.hrtime.bigint() - started) / 1e6;
          const errorCodes = (errors ?? []).map((e) => String(e.extensions?.code ?? 'UNKNOWN'));
          contextValue.logger.info(
            {
              operationName: request.operationName ?? null,
              operationType: operation?.operation ?? null,
              durationMs: Math.round(durationMs * 10) / 10,
              errorCodes,
            },
            'graphql operation',
          );
        },
      };
    },
  };
}
