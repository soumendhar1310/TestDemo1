import { ApolloClient, InMemoryCache, gql } from '@apollo/client';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { GRAPHQL_URL, authLink, createApolloClient } from '../lib/apollo-client';
import { getToken, setSession } from '../lib/session';
import { PRINCIPAL } from '../test/render';

const Q = gql`
  query Me {
    me {
      userId
    }
  }
`;

afterEach(() => vi.unstubAllGlobals());

function stubFetch(status: number, body: unknown) {
  const fetchMock = vi.fn<(url: string, init?: RequestInit) => Promise<Response>>(async () => new Response(JSON.stringify(body), { status, headers: { 'content-type': 'application/json' } }));
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

describe('apollo client', () => {
  it('uses a relative /graphql URL, never an absolute one', () => {
    expect(GRAPHQL_URL).toBe('/graphql');
    expect(GRAPHQL_URL).not.toMatch(/^[a-z]+:\/\//i);
    expect(authLink).toBeDefined();
  });

  it('sends a fresh X-Correlation-ID per operation and the bearer token', async () => {
    setSession({ token: 'abc', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: PRINCIPAL });
    const fetchMock = stubFetch(200, { data: { me: { __typename: 'Principal', userId: '1' } } });
    const client = createApolloClient(() => undefined);
    await client.query({ query: Q, fetchPolicy: 'network-only' });
    await client.query({ query: Q, fetchPolicy: 'network-only' });
    const headers = fetchMock.mock.calls.map((c) => c[1]?.headers as Record<string, string>);
    expect(fetchMock.mock.calls[0][0]).toBe('/graphql');
    expect(headers[0].authorization).toBe('Bearer abc');
    expect(headers[0]["x-correlation-id"]).toBeTruthy();
    expect(headers[0]["x-correlation-id"]).not.toBe(headers[1]["x-correlation-id"]);
  });

  it('clears the session and redirects on UNAUTHENTICATED', async () => {
    setSession({ token: 'abc', expiresAt: new Date(Date.now() + 3600_000).toISOString(), principal: PRINCIPAL });
    stubFetch(200, { errors: [{ message: 'no', extensions: { code: 'UNAUTHENTICATED' } }], data: null });
    const redirect = vi.fn();
    const client: ApolloClient<object> = createApolloClient(redirect);
    await client.query({ query: Q, fetchPolicy: 'network-only', errorPolicy: 'all' }).catch(() => undefined);
    expect(redirect).toHaveBeenCalledTimes(1);
    expect(getToken()).toBeNull();
    expect(new InMemoryCache()).toBeDefined();
  });

  it('does not treat a failed Login as an expired session', async () => {
    const Login = gql`
      mutation Login {
        logout {
          success
        }
      }
    `;
    stubFetch(200, { errors: [{ message: 'bad', extensions: { code: 'UNAUTHENTICATED' } }], data: null });
    const redirect = vi.fn();
    const client = createApolloClient(redirect);
    await client.mutate({ mutation: Login }).catch(() => undefined);
    expect(redirect).not.toHaveBeenCalled();
  });
});
