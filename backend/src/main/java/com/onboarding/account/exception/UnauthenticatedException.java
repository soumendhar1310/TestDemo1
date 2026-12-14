package com.onboarding.account.exception;

public class UnauthenticatedException extends ApiException {

  private static final long serialVersionUID = 1L;

  public UnauthenticatedException(String message) {
    super(401, "UNAUTHENTICATED", message);
  }
}
