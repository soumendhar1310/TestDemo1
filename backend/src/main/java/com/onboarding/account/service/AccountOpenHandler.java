package com.onboarding.account.service;

import com.onboarding.account.adapter.CoreBankingPort;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.model.WorkType;
import org.springframework.stereotype.Component;

/**
 * Calls core banking with the idempotency key and writes the account only on an authoritative success. A failure
 * throws, so the item retries and the application stays APPROVED.
 */
@Component
public class AccountOpenHandler implements WorkItemHandler {

  private final CoreBankingPort port;
  private final AccountService accounts;

  public AccountOpenHandler(CoreBankingPort port, AccountService accounts) {
    this.port = port;
    this.accounts = accounts;
  }

  @Override
  public WorkType workType() {
    return WorkType.ACCOUNT_OPEN;
  }

  @Override
  public void handle(WorkClaim claim) {
    String key = claim.payloadReference() == null ? "open-" + claim.applicationId() : claim.payloadReference();
    CoreBankingPort.OpenResult result = port.openAccount(new CoreBankingPort.OpenRequest(claim.applicationId(), key));
    if (result == null || !result.success()) {
      throw new IllegalStateException("Core banking did not confirm the account");
    }
    accounts.recordOpened(claim.applicationId(), key, result.coreBankingReference(), result.sortCode(),
        result.accountNumber());
  }
}
