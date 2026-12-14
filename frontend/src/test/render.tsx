import { ApolloClient, ApolloLink, InMemoryCache, Observable, type FetchResult, type Operation } from '@apollo/client';
import { ApolloProvider } from '@apollo/client';
import { render } from '@testing-library/react';
import type { ReactElement } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { AuthProvider } from '../lib/auth-context';

export type Responder = (op: Operation) => FetchResult | Error;

/** An Apollo client whose "network" is a function, so tests pick the answer per operation. */
export function mockClient(responder: Responder) {
  const calls: Operation[] = [];
  const link = new ApolloLink(
    (op) =>
      new Observable<FetchResult>((sub) => {
        calls.push(op);
        const r = responder(op);
        if (r instanceof Error) sub.error(r);
        else {
          sub.next(r);
          sub.complete();
        }
      }),
  );
  return { client: new ApolloClient({ link, cache: new InMemoryCache() }), calls };
}

export const PRINCIPAL = {
  __typename: 'Principal' as const,
  userId: 'u1',
  loginName: 'applicant@test.local',
  displayName: 'Test Applicant',
  principalType: 'APPLICANT',
  roles: ['APPLICANT'],
  applicantId: 'a1',
  analystId: null,
};

/** The one render helper: the providers the app really wraps pages in. */
export function renderApp(ui: ReactElement, opts: { route?: string; responder?: Responder } = {}) {
  const { client, calls } = mockClient(opts.responder ?? (() => ({ data: {} })));
  const result = render(
    <ApolloProvider client={client}>
      <AuthProvider>
        <MemoryRouter initialEntries={[opts.route ?? '/']}>{ui}</MemoryRouter>
      </AuthProvider>
    </ApolloProvider>,
  );
  return { ...result, client, calls };
}
