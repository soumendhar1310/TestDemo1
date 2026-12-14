import type { Logger } from 'pino';
import pino from 'pino';
import { parseConfig, type Config } from '../src/config.js';
import { buildContext, type GraphQLContext } from '../src/context.js';
import { buildServer } from '../src/server.js';

export interface RecordedCall {
  url: string;
  method: string;
  headers: Record<string, string>;
}

export type Handler = (call: RecordedCall, body: string | undefined) => Response | Promise<Response>;

export function testConfig(overrides: Record<string, string> = {}): Config {
  return parseConfig({ BACKEND_URL: 'http://backend.test:8080', LOG_LEVEL: 'silent', ...overrides });
}

export function silentLogger(): Logger {
  return pino({ level: 'silent' });
}

export function jsonResponse(status: number, body?: unknown, contentType = 'application/json'): Response {
  return new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: body === undefined ? {} : { 'content-type': contentType },
  });
}

export function problemResponse(status: number, body: Record<string, unknown>): Response {
  return jsonResponse(status, body, 'application/problem+json');
}

/** A fetch stand-in that records every call and answers with `handler`. */
export function stubFetch(handler: Handler): { fetch: typeof fetch; calls: RecordedCall[] } {
  const calls: RecordedCall[] = [];
  const stub = async (input: string | URL | Request, init?: RequestInit): Promise<Response> => {
    const headers: Record<string, string> = {};
    new Headers(init?.headers).forEach((value, key) => {
      headers[key] = value;
    });
    const call: RecordedCall = { url: String(input), method: init?.method ?? 'GET', headers };
    calls.push(call);
    const answer = Promise.resolve(handler(call, typeof init?.body === 'string' ? init.body : undefined));
    const signal = init?.signal;
    if (!signal) return answer;
    return Promise.race([
      answer,
      new Promise<Response>((_resolve, reject) => {
        const fail = (): void => reject(signal.reason ?? new DOMException('aborted', 'AbortError'));
        if (signal.aborted) fail();
        else signal.addEventListener('abort', fail, { once: true });
      }),
    ]);
  };
  return { fetch: stub as typeof fetch, calls };
}

export interface Harness {
  run: (
    query: string,
    options?: { variables?: Record<string, unknown>; headers?: Record<string, string> },
  ) => Promise<{ data?: Record<string, unknown> | null; errors?: ReadonlyArray<{ message: string; extensions?: Record<string, unknown> }> }>;
  calls: RecordedCall[];
  context: (headers?: Record<string, string>) => GraphQLContext;
}

export function harness(handler: Handler, configOverrides: Record<string, string> = {}): Harness {
  const config = testConfig(configOverrides);
  const logger = silentLogger();
  const { fetch: fetchFn, calls } = stubFetch(handler);
  const server = buildServer(config);
  const context = (headers: Record<string, string> = {}): GraphQLContext =>
    buildContext({ config, logger, dataSource: { fetch: fetchFn as never } }, headers, '203.0.113.9');
  return {
    calls,
    context,
    async run(query, options = {}) {
      const response = await server.executeOperation(
        { query, variables: options.variables },
        { contextValue: context(options.headers) },
      );
      if (response.body.kind !== 'single') throw new Error('expected a single response');
      return response.body.singleResult as never;
    },
  };
}
