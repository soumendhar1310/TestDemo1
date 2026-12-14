package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.onboarding.account.adapter.CopPort;
import com.onboarding.account.adapter.SandboxCopAdapter;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The sandbox classification rules the link depends on. */
class PayeeServiceTest {

  private final SandboxCopAdapter adapter = new SandboxCopAdapter();

  private CopPort.Classification check(String holder, String payee, String account) {
    return adapter.check(new CopPort.CopRequest(UUID.randomUUID(), payee, account, holder)).classification();
  }

  @Test
  void anExactNameIsAMatchCaseInsensitively() {
    assertThat(check("Kira Tan", "kira  TAN", "20012345678")).isEqualTo(CopPort.Classification.MATCH);
  }

  @Test
  void oneDifferingNameTokenIsACloseMatch() {
    assertThat(check("Kira Tan", "Kira Tann", "20012345678")).isEqualTo(CopPort.Classification.CLOSE_MATCH);
  }

  @Test
  void anythingElseIsNoMatch() {
    assertThat(check("Kira Tan", "Someone Else", "20012345678")).isEqualTo(CopPort.Classification.NO_MATCH);
    assertThat(check("Kira Tan", "Kira", "20012345678")).isEqualTo(CopPort.Classification.NO_MATCH);
  }

  @Test
  void aGatewayThatDoesNotAnswerThrowsAndTheRawAccountNeverAppearsInTheRequestText() {
    CopPort.CopRequest request = new CopPort.CopRequest(UUID.randomUUID(), "Kira Tan", "20010000", "Kira Tan");
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> adapter.check(request))
        .isInstanceOf(IllegalStateException.class);
    assertThat(request.toString()).doesNotContain("20010000");
  }
}
