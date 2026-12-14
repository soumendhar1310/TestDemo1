package com.onboarding.account.exception;

/** An external capability did not answer in time or is unavailable: 503, nothing changed. */
public class DependencyUnavailableException extends ApiException {

  private static final long serialVersionUID = 1L;

  public DependencyUnavailableException(String message) {
    super(503, "DEPENDENCY_UNAVAILABLE", message);
  }
}
