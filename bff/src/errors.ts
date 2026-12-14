import { GraphQLError } from 'graphql';

/** The one table mapping backend HTTP status to extensions.code. */
const STATUS_CODES: Readonly<Record<number, string>> = {
  400: 'BAD_USER_INPUT',
  401: 'UNAUTHENTICATED',
  403: 'FORBIDDEN',
  404: 'NOT_FOUND',
  409: 'CONFLICT',
  429: 'RATE_LIMITED',
};

export const INTERNAL_SERVER_ERROR = 'INTERNAL_SERVER_ERROR';
export const GENERIC_SERVER_MESSAGE = 'The service is temporarily unavailable. Please try again.';

export interface FieldError {
  field: string;
  message: string;
}

export interface BackendProblem {
  code?: string;
  detail?: string;
  correlationId?: string;
  errors?: FieldError[];
  failingGates?: string[];
}

export function codeForStatus(status: number): string {
  const mapped = STATUS_CODES[status];
  if (mapped) return mapped;
  return INTERNAL_SERVER_ERROR;
}

function isRecord(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null && !Array.isArray(v);
}

/** Narrows an unknown response body to the RFC 9457 fields the BFF forwards. */
export function parseProblem(body: unknown): BackendProblem {
  if (!isRecord(body)) return {};
  const problem: BackendProblem = {};
  if (typeof body.code === 'string') problem.code = body.code;
  if (typeof body.detail === 'string') problem.detail = body.detail;
  if (typeof body.correlationId === 'string') problem.correlationId = body.correlationId;
  if (Array.isArray(body.errors)) {
    problem.errors = body.errors.flatMap((e): FieldError[] =>
      isRecord(e) && typeof e.field === 'string' && typeof e.message === 'string'
        ? [{ field: e.field, message: e.message }]
        : [],
    );
  }
  if (Array.isArray(body.failingGates)) {
    problem.failingGates = body.failingGates.filter((g): g is string => typeof g === 'string');
  }
  return problem;
}

/** Builds the GraphQLError for a backend status. 5xx and unmapped statuses never expose backend detail. */
export function errorFromStatus(status: number, problem: BackendProblem, fallbackCorrelationId?: string): GraphQLError {
  const code = codeForStatus(status);
  const correlationId = problem.correlationId ?? fallbackCorrelationId;
  const extensions: Record<string, unknown> = { code, status };
  if (problem.code) extensions.backendCode = problem.code;
  if (correlationId) extensions.correlationId = correlationId;
  if (problem.failingGates && problem.failingGates.length > 0) extensions.failingGates = problem.failingGates;
  if (code === 'BAD_USER_INPUT') extensions.fieldErrors = problem.errors ?? [];
  const message = code === INTERNAL_SERVER_ERROR ? GENERIC_SERVER_MESSAGE : (problem.detail ?? code);
  return new GraphQLError(message, { extensions });
}

/** Timeouts and connection failures. */
export function unavailableError(correlationId?: string): GraphQLError {
  return new GraphQLError(GENERIC_SERVER_MESSAGE, {
    extensions: { code: INTERNAL_SERVER_ERROR, ...(correlationId ? { correlationId } : {}) },
  });
}
