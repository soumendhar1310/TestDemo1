package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.onboarding.account.adapter.CaseManagementPort;
import com.onboarding.account.adapter.IdentityProviderPort;
import com.onboarding.account.adapter.SandboxCaseManagementAdapter;
import com.onboarding.account.adapter.SandboxIdentityProviderAdapter;
import com.onboarding.account.adapter.SandboxScreeningAdapter;
import com.onboarding.account.adapter.ScreeningPort;
import com.onboarding.account.model.DocumentType;
import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import com.onboarding.account.model.MatchOutcome;
import com.onboarding.account.model.ReferralTrigger;
import com.onboarding.account.model.ScreeningType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SandboxAdapterTest {

  private static final LocalDate TODAY = LocalDate.of(2025, 6, 1);
  private final SandboxIdentityProviderAdapter identity = new SandboxIdentityProviderAdapter();
  private final SandboxScreeningAdapter screening = new SandboxScreeningAdapter();

  private IdentityProviderPort.VerifyResult verify(String email, IdentityMethod method, LocalDate expiry) {
    return identity.verify(new IdentityProviderPort.VerifyRequest(UUID.randomUUID(), email, method,
        method == IdentityMethod.DOCUMENT ? DocumentType.PASSPORT : null, expiry, null, TODAY));
  }

  @Test
  void identityOutcomeFollowsTheEmailPrefix() {
    assertThat(verify("amara@demo.local", IdentityMethod.DIGITAL, null).result()).isEqualTo(IdentityResult.PASSED);
    assertThat(verify("idfail.x@demo.local", IdentityMethod.DIGITAL, null).result()).isEqualTo(IdentityResult.FAILED);
    assertThat(verify("unavail.x@demo.local", IdentityMethod.DIGITAL, null).result())
        .isEqualTo(IdentityResult.UNAVAILABLE);
  }

  @Test
  void theDocumentRouteWorksWhenTheDigitalProviderIsUnavailableButAnExpiredDocumentFails() {
    assertThat(verify("unavail.x@demo.local", IdentityMethod.DOCUMENT, TODAY.plusYears(2)).result())
        .isEqualTo(IdentityResult.PASSED);
    IdentityProviderPort.VerifyResult expired = verify("a@demo.local", IdentityMethod.DOCUMENT, TODAY.minusDays(1));
    assertThat(expired.result()).isEqualTo(IdentityResult.FAILED);
    assertThat(expired.failureClassification()).isEqualTo("DOCUMENT_EXPIRED");
  }

  private ScreeningPort.ScreeningOutcome screen(String email) {
    return screening.screen(new ScreeningPort.ScreeningRequest(UUID.randomUUID(), email, "run-1"));
  }

  @Test
  void screeningOutcomeFollowsTheEmailPrefix() {
    ScreeningPort.ScreeningOutcome clean = screen("a@demo.local");
    assertThat(clean.outcomes().values()).containsOnly(MatchOutcome.CLEAR);
    assertThat(clean.riskScore()).isEqualTo(SandboxScreeningAdapter.LOW_SCORE);

    assertThat(screen("pep.x@demo.local").outcomes().get(ScreeningType.PEP)).isEqualTo(MatchOutcome.MATCH);
    assertThat(screen("pep.x@demo.local").outcomes().get(ScreeningType.SANCTIONS)).isEqualTo(MatchOutcome.CLEAR);
    assertThat(screen("highrisk.x@demo.local").riskScore()).isEqualTo(SandboxScreeningAdapter.HIGH_SCORE);
    assertThat(screen("unavail.x@demo.local").outcomes().values()).containsOnly(MatchOutcome.UNAVAILABLE);
  }

  @Test
  void caseManagementIsDeterministicAndRepeatSafe() {
    SandboxCaseManagementAdapter cases = new SandboxCaseManagementAdapter();
    CaseManagementPort.CaseRequest request =
        new CaseManagementPort.CaseRequest("RC-1100", UUID.randomUUID(), ReferralTrigger.PEP, Instant.now());
    String first = cases.createCase(request);
    assertThat(cases.createCase(request)).isEqualTo(first);
    assertThat(cases.created()).hasSize(1);
  }
}
