import { describe, expect, it } from 'vitest';
import { GENERIC_SERVER_MESSAGE, codeForStatus, errorFromStatus, parseProblem, unavailableError } from '../src/errors.js';

describe('status to extensions.code table', () => {
  it.each([
    [400, 'BAD_USER_INPUT'],
    [401, 'UNAUTHENTICATED'],
    [403, 'FORBIDDEN'],
    [404, 'NOT_FOUND'],
    [409, 'CONFLICT'],
    [429, 'RATE_LIMITED'],
    [500, 'INTERNAL_SERVER_ERROR'],
    [502, 'INTERNAL_SERVER_ERROR'],
    [503, 'INTERNAL_SERVER_ERROR'],
    [504, 'INTERNAL_SERVER_ERROR'],
  ])('maps %i to %s', (status, code) => {
    expect(codeForStatus(status)).toBe(code);
    expect(errorFromStatus(status, {}).extensions.code).toBe(code);
  });

  it('passes backendCode, correlationId and fieldErrors for a 400', () => {
    const problem = parseProblem({
      code: 'VALIDATION_FAILED',
      detail: 'The request is not valid',
      correlationId: 'corr-12345678',
      errors: [{ field: 'loginName', code: 'NotBlank', message: 'must not be blank' }, 'junk'],
    });
    const err = errorFromStatus(400, problem);
    expect(err.message).toBe('The request is not valid');
    expect(err.extensions).toMatchObject({
      code: 'BAD_USER_INPUT',
      backendCode: 'VALIDATION_FAILED',
      correlationId: 'corr-12345678',
      fieldErrors: [{ field: 'loginName', message: 'must not be blank' }],
    });
  });

  it('forwards the 4xx detail', () => {
    expect(errorFromStatus(409, { detail: 'Already started' }).message).toBe('Already started');
  });

  it('replaces the message for 5xx and never exposes detail', () => {
    const err = errorFromStatus(500, { detail: 'NullPointerException at Foo.java:12', code: 'INTERNAL' });
    expect(err.message).toBe(GENERIC_SERVER_MESSAGE);
    expect(err.message).not.toContain('NullPointer');
    expect(err.extensions.backendCode).toBe('INTERNAL');
  });

  it('uses the fallback correlation id when the backend sent none', () => {
    expect(errorFromStatus(404, {}, 'fallback-1').extensions.correlationId).toBe('fallback-1');
  });

  it('treats a timeout or connection failure as INTERNAL_SERVER_ERROR', () => {
    const err = unavailableError('c-1');
    expect(err.extensions).toMatchObject({ code: 'INTERNAL_SERVER_ERROR', correlationId: 'c-1' });
  });

  it('parseProblem tolerates non-object bodies', () => {
    expect(parseProblem('oops')).toEqual({});
    expect(parseProblem(null)).toEqual({});
  });
});
