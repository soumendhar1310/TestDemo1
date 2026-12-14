package com.onboarding.account.exception;

import java.util.List;

/** An opening or transition gate is not satisfied. Names the failing gates, never their data. */
public class GateFailedException extends ApiException {

  private static final long serialVersionUID = 1L;

  private final transient List<String> failingGates;

  public GateFailedException(String code, String message, List<String> failingGates) {
    super(409, code, message);
    this.failingGates = List.copyOf(failingGates);
  }

  public List<String> getFailingGates() { return failingGates; }
}
