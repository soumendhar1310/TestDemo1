import {
  RESTDataSource,
  type AugmentedRequest,
  type DataSourceConfig,
  type DataSourceFetchResult,
  type DataSourceRequest,
} from '@apollo/datasource-rest';
import type { FetcherResponse } from '@apollo/utils.fetcher';
import { errorFromStatus, parseProblem, unavailableError } from '../errors.js';

/** The only client headers that reach the backend. Never cookies, never arbitrary headers. */
export const FORWARDED_HEADERS = [
  'authorization',
  'x-correlation-id',
  'traceparent',
  'x-forwarded-for',
  'accept-language',
  'idempotency-key',
] as const;

export interface RequestInfo {
  /** Incoming client headers, lower-cased keys. */
  headers: Readonly<Record<string, string | undefined>>;
  correlationId: string;
}

export interface BackendOptions {
  baseURL: string;
  timeoutMs: number;
  request: RequestInfo;
  /** Test seam: lets a test inject `fetch`. */
  dataSource?: DataSourceConfig;
}

function isTimeout(err: unknown): boolean {
  return err instanceof Error && (err.name === 'AbortError' || err.name === 'TimeoutError');
}

/** Errors this layer already translated carry `extensions`; anything else is a transport failure. */
function isTranslated(err: unknown): boolean {
  return typeof err === 'object' && err !== null && 'extensions' in err;
}

/** Base class of every per-domain data source: header allow-list, timeout, retry rule, error translation. */
export abstract class BaseApi extends RESTDataSource {
  override baseURL: string;
  private readonly timeoutMs: number;
  private readonly request: RequestInfo;

  constructor(options: BackendOptions) {
    super(options.dataSource);
    this.baseURL = options.baseURL.endsWith('/') ? options.baseURL : `${options.baseURL}/`;
    this.timeoutMs = options.timeoutMs;
    this.request = options.request;
  }

  protected override willSendRequest(_path: string, request: AugmentedRequest): void {
    for (const name of FORWARDED_HEADERS) {
      const value = this.request.headers[name];
      // A header a write method set itself (the mutation's own Idempotency-Key) wins over the inbound one.
      if (value && request.headers[name] === undefined) request.headers[name] = value;
    }
    request.headers['x-correlation-id'] = this.request.correlationId;
    request.signal = AbortSignal.timeout(this.timeoutMs);
  }

  /** A GET is retried once, and only on a connection error (never a timeout, never a response). Writes are never retried. */
  override async fetch<TResult>(path: string, incomingRequest?: DataSourceRequest): Promise<DataSourceFetchResult<TResult>> {
    const attempts = (incomingRequest?.method ?? 'GET') === 'GET' ? 2 : 1;
    let lastError: unknown;
    for (let attempt = 1; attempt <= attempts; attempt += 1) {
      try {
        return await super.fetch<TResult>(path, incomingRequest);
      } catch (err) {
        lastError = err;
        if (isTranslated(err) || isTimeout(err)) break;
      }
    }
    if (isTranslated(lastError)) throw lastError;
    throw unavailableError(this.request.correlationId);
  }

  protected override async throwIfResponseIsError(options: {
    response: FetcherResponse;
    parsedBody: unknown;
  }): Promise<void> {
    const { response, parsedBody } = options;
    if (response.ok) return;
    throw errorFromStatus(response.status, parseProblem(parsedBody), this.request.correlationId);
  }
}
