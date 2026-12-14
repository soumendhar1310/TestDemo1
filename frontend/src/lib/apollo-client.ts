import { ApolloClient, ApolloLink, HttpLink, InMemoryCache } from '@apollo/client';
import { onError } from '@apollo/client/link/error';
import { clearSession, getToken } from './session';

/** The only place the endpoint is formed. Same-origin by default; the dev server and nginx forward it to the BFF. */
export const GRAPHQL_URL: string = import.meta.env.VITE_GRAPHQL_URL ?? '/graphql';

/** Operations whose UNAUTHENTICATED answer means "bad credentials", not "session expired". */
const CREDENTIAL_OPERATIONS = new Set(['Login']);

export function newCorrelationId(): string {
  return globalThis.crypto.randomUUID();
}

export const authLink = new ApolloLink((operation, forward) => {
  const token = getToken();
  operation.setContext(({ headers }: { headers?: Record<string, string> }) => ({
    headers: {
      ...headers,
      'X-Correlation-ID': newCorrelationId(),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
  }));
  return forward(operation);
});

function defaultRedirectToLogin(): void {
  if (window.location.pathname !== '/login') window.location.assign('/login');
}

export function createErrorLink(onUnauthenticated: () => void = defaultRedirectToLogin): ApolloLink {
  return onError(({ graphQLErrors, networkError, operation }) => {
    if (CREDENTIAL_OPERATIONS.has(operation.operationName)) return;
    const codeInGraphQL = graphQLErrors?.some((e) => e.extensions?.code === 'UNAUTHENTICATED') ?? false;
    const status = (networkError as { statusCode?: number } | undefined)?.statusCode;
    if (codeInGraphQL || status === 401) {
      clearSession();
      onUnauthenticated();
    }
  });
}

export function createApolloClient(onUnauthenticated?: () => void): ApolloClient<object> {
  const httpLink = new HttpLink({ uri: GRAPHQL_URL });
  return new ApolloClient({
    link: ApolloLink.from([authLink, createErrorLink(onUnauthenticated), httpLink]),
    cache: new InMemoryCache(),
  });
}

export const apolloClient = createApolloClient();
