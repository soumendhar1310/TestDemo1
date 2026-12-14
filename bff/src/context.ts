import { randomUUID } from 'node:crypto';
import type { Logger } from 'pino';
import type { Config } from './config.js';
import { ApplicationsApi, type ApplicationResponse } from './datasources/applications-api.js';
import { AuthApi } from './datasources/auth-api.js';
import { AccountsApi } from './datasources/accounts-api.js';
import { ConsentsApi } from './datasources/consents-api.js';
import { DecisionsApi, type DecisionResponse } from './datasources/decisions-api.js';
import { FundingApi } from './datasources/funding-api.js';
import { IdentityApi } from './datasources/identity-api.js';
import { PayeesApi, type PayeeResponse } from './datasources/payees-api.js';
import { ReferralsApi } from './datasources/referrals-api.js';
import { TermsApi } from './datasources/terms-api.js';
import { ProductsApi, type ProductResponse } from './datasources/products-api.js';
import type DataLoader from 'dataloader';
import { byIdLoader, payeeLoader } from './loaders/batch.js';
import type { BackendOptions, RequestInfo } from './datasources/base-api.js';

export interface DataSources {
  auth: AuthApi;
  products: ProductsApi;
  applications: ApplicationsApi;
  identity: IdentityApi;
  referrals: ReferralsApi;
  decisions: DecisionsApi;
  terms: TermsApi;
  consents: ConsentsApi;
  payees: PayeesApi;
  funding: FundingApi;
  accounts: AccountsApi;
}

/** Per-request DataLoaders, created in `buildContext` and never shared between requests. */
export interface Loaders {
  productsById: DataLoader<string, ProductResponse | null>;
  applicationsById: DataLoader<string, ApplicationResponse | null>;
  decisionsById: DataLoader<string, DecisionResponse | null>;
  /** Keyed `applicationId:payeeId`; one backend call per application in a batch. */
  payeesById: DataLoader<string, PayeeResponse | null>;
}

export interface GraphQLContext {
  correlationId: string;
  logger: Logger;
  dataSources: DataSources;
  loaders: Loaders;
}

export interface ContextDeps {
  config: Config;
  logger: Logger;
  /** Test seam passed to every data source. */
  dataSource?: BackendOptions['dataSource'];
}

const CORRELATION_ID_PATTERN = /^[A-Za-z0-9._-]{8,64}$/;

/** Reuse a well-formed inbound correlation id, otherwise generate one. */
export function resolveCorrelationId(header: string | undefined): string {
  return header !== undefined && CORRELATION_ID_PATTERN.test(header) ? header : randomUUID();
}

/** The one context factory. Data sources and loaders are per request, so nothing is shared between users. */
export function buildContext(
  deps: ContextDeps,
  headers: Readonly<Record<string, string | undefined>>,
  remoteAddress?: string,
): GraphQLContext {
  const correlationId = resolveCorrelationId(headers['x-correlation-id']);
  const forwardedFor = headers['x-forwarded-for'] ?? remoteAddress;
  const request: RequestInfo = {
    headers: { ...headers, ...(forwardedFor ? { 'x-forwarded-for': forwardedFor } : {}) },
    correlationId,
  };
  const options: BackendOptions = {
    baseURL: deps.config.backendUrl,
    timeoutMs: deps.config.backendTimeoutMs,
    request,
    ...(deps.dataSource ? { dataSource: deps.dataSource } : {}),
  };
  const dataSources: DataSources = {
    auth: new AuthApi(options),
    products: new ProductsApi(options),
    applications: new ApplicationsApi(options),
    identity: new IdentityApi(options),
    referrals: new ReferralsApi(options),
    decisions: new DecisionsApi(options),
    terms: new TermsApi(options),
    consents: new ConsentsApi(options),
    payees: new PayeesApi(options),
    funding: new FundingApi(options),
    accounts: new AccountsApi(options),
  };
  return {
    correlationId,
    logger: deps.logger.child({ correlationId }),
    dataSources,
    loaders: {
      productsById: byIdLoader((ids) => dataSources.products.listByIds(ids)),
      applicationsById: byIdLoader((ids) => dataSources.applications.listByIds(ids)),
      decisionsById: byIdLoader((ids) => dataSources.decisions.listByIds(ids)),
      payeesById: payeeLoader(dataSources.payees),
    },
  };
}
