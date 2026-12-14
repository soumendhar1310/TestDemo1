package com.onboarding.account.adapter;

/** Core-banking account opening. Called only by the ACCOUNT_OPEN work item handler. */
public interface CoreBankingPort {

  record OpenRequest(java.util.UUID applicationId, String idempotencyKey) {}

  /** {@code success} is true only for an authoritative result; the identifiers are never logged. */
  record OpenResult(boolean success, String coreBankingReference, String sortCode, String accountNumber) {}

  OpenResult openAccount(OpenRequest request);
}
