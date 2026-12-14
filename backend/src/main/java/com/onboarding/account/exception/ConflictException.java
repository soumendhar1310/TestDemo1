package com.onboarding.account.exception;

public class ConflictException extends ApiException {

  private static final long serialVersionUID = 1L;

  public ConflictException(String message) {
    super(409, "CONFLICT", message);
  }
}
