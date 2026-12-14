package com.onboarding.account.adapter;

import java.util.UUID;

/** Confirmation of Payee gateway (ISO 20022 compatible). Called synchronously, bounded by policy. */
public interface CopPort {

  enum Classification { MATCH, CLOSE_MATCH, NO_MATCH }

  /** {@code holderName} is the name the applicant is registered under; the account value is never logged. */
  record CopRequest(UUID applicationId, String payeeName, String accountValue, String holderName) {
    @Override
    public String toString() {
      return "CopRequest[applicationId=" + applicationId + "]";
    }
  }

  record CopResult(Classification classification, String providerReference) {}

  /** Returns a recordable result, or throws when the gateway does not answer. */
  CopResult check(CopRequest request);
}
