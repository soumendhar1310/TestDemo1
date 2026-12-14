import { ApolloError } from '@apollo/client';

export interface FieldIssue {
  field: string;
  message: string;
}

export interface DescribedError {
  /** Safe, user-facing text. Never raw server detail for unexpected failures. */
  message: string;
  correlationId?: string;
  /** GraphQL error code when the server answered (BAD_USER_INPUT, CONFLICT, ...). Absent for network failures. */
  code?: string;
  fieldErrors: FieldIssue[];
}

export const GENERIC_MESSAGE = 'Something went wrong on our side. Please try again in a moment.';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null;
}

function toIssues(value: unknown): FieldIssue[] {
  if (!Array.isArray(value)) return [];
  const out: FieldIssue[] = [];
  for (const item of value) {
    if (isRecord(item) && typeof item.field === 'string') {
      out.push({ field: item.field, message: typeof item.message === 'string' ? item.message : '' });
    }
  }
  return out;
}

/** Turns anything thrown by Apollo into a message, a correlation id and the backend's per-field errors. */
export function describeError(error: unknown): DescribedError {
  if (error instanceof ApolloError) {
    const first = error.graphQLErrors[0];
    if (first) {
      const ext = first.extensions ?? {};
      const code = typeof ext.code === 'string' ? ext.code : undefined;
      const correlationId = typeof ext.correlationId === 'string' ? ext.correlationId : undefined;
      const fieldErrors = toIssues(ext.fieldErrors);
      const userFacing = code === 'BAD_USER_INPUT' || code === 'CONFLICT' || code === 'UNAUTHENTICATED' || code === 'FORBIDDEN';
      return { message: userFacing && first.message ? first.message : GENERIC_MESSAGE, correlationId, code, fieldErrors };
    }
  }
  return { message: GENERIC_MESSAGE, fieldErrors: [] };
}
