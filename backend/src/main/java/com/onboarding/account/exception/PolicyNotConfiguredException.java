package com.onboarding.account.exception;

/** A policy value is missing or still pending approval: the operation fails safe. */
public class PolicyNotConfiguredException extends ApiException {

  private static final long serialVersionUID = 1L;

  public PolicyNotConfiguredException(String policyKey) {
    super(503, "POLICY_NOT_CONFIGURED", "Policy value is not configured: " + policyKey);
  }
}
