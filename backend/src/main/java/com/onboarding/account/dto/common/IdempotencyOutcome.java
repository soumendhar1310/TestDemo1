package com.onboarding.account.dto.common;

/** Result of an idempotency check: run the operation, or replay the stored response. */
public record IdempotencyOutcome(boolean replay, int responseStatus, String responseReference) {

  public static IdempotencyOutcome proceed() {
    return new IdempotencyOutcome(false, 0, null);
  }

  public static IdempotencyOutcome replayOf(int status, String reference) {
    return new IdempotencyOutcome(true, status, reference);
  }
}
