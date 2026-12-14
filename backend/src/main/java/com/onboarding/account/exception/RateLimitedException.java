package com.onboarding.account.exception;

public class RateLimitedException extends ApiException {

  private static final long serialVersionUID = 1L;

  public RateLimitedException(String message) {
    super(429, "RATE_LIMITED", message);
  }
}
