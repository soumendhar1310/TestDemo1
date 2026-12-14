package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.repository.ApplicationRepository;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Role checks the queue relies on. The queue itself is covered end to end in ReferralAcceptanceTest. */
class ReferralQueueServiceTest {

  @Test
  void onlyAnOnboardingAnalystPassesTheAnalystCheck() {
    ApplicationAccess access = new ApplicationAccess(mock(ApplicationRepository.class));
    UUID id = UUID.randomUUID();
    CurrentUser analyst = new CurrentUser(id, UUID.randomUUID(), "a", "ANALYST", id, Set.of("ONBOARDING_ANALYST"));
    CurrentUser applicant = new CurrentUser(id, UUID.randomUUID(), "a", "APPLICANT", id, Set.of("APPLICANT"));
    CurrentUser noRole = new CurrentUser(id, UUID.randomUUID(), "a", "ANALYST", id, Set.of());
    assertThat(access.analyst(analyst)).isEqualTo(id);
    assertThatThrownBy(() -> access.analyst(applicant)).isInstanceOf(ForbiddenException.class);
    assertThatThrownBy(() -> access.analyst(noRole)).isInstanceOf(ForbiddenException.class);
  }
}
