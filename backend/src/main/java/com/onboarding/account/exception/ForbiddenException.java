package com.onboarding.account.exception;

public class ForbiddenException extends ApiException {

  private static final long serialVersionUID = 1L;

  public ForbiddenException(String message) {
    super(403, "FORBIDDEN", message);
  }
}
