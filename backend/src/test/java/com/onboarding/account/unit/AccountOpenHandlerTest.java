package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.adapter.CoreBankingPort;
import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.service.AccountOpenHandler;
import com.onboarding.account.service.AccountService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountOpenHandlerTest {

  private final UUID applicationId = UUID.randomUUID();
  private final WorkClaim claim = new WorkClaim(UUID.randomUUID(), WorkType.ACCOUNT_OPEN, applicationId, null, null, 1,
      5, "client-key-1", "corr");

  @Test
  void onAuthoritativeSuccessTheAccountIsRecordedWithTheKey() {
    CoreBankingPort port = mock(CoreBankingPort.class);
    AccountService accounts = mock(AccountService.class);
    when(port.openAccount(any())).thenReturn(new CoreBankingPort.OpenResult(true, "REF-1", "00-00-00", "12345678"));
    new AccountOpenHandler(port, accounts).handle(claim);
    verify(accounts).recordOpened(applicationId, "client-key-1", "REF-1", "00-00-00", "12345678");
  }

  @Test
  void aFailureThrowsSoTheItemRetriesAndNothingIsWritten() {
    CoreBankingPort port = mock(CoreBankingPort.class);
    AccountService accounts = mock(AccountService.class);
    when(port.openAccount(any())).thenReturn(new CoreBankingPort.OpenResult(false, null, null, null));
    assertThatThrownBy(() -> new AccountOpenHandler(port, accounts).handle(claim))
        .isInstanceOf(IllegalStateException.class);
    verify(accounts, never()).recordOpened(any(), any(), any(), any(), any());
    when(port.openAccount(any())).thenThrow(new IllegalStateException("timeout"));
    assertThatThrownBy(() -> new AccountOpenHandler(port, accounts).handle(claim))
        .isInstanceOf(IllegalStateException.class);
    verify(accounts, never()).recordOpened(any(), any(), any(), any(), any());
  }
}
