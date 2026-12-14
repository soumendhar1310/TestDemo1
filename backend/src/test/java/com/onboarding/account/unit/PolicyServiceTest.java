package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.onboarding.account.exception.PolicyNotConfiguredException;
import com.onboarding.account.model.ApprovalStatus;
import com.onboarding.account.model.PolicySetting;
import com.onboarding.account.model.PolicyValueType;
import com.onboarding.account.repository.PolicySettingRepository;
import com.onboarding.account.service.PolicyService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PolicyServiceTest {

  @Mock PolicySettingRepository repository;
  @InjectMocks PolicyService service;

  private static PolicySetting setting(String value, ApprovalStatus status) {
    return new PolicySetting("k", PolicyValueType.INTEGER, value, status, "d", "FR-001");
  }

  @Test
  void pendingApprovalFailsSafe() {
    when(repository.findById("k")).thenReturn(Optional.of(setting(null, ApprovalStatus.PENDING_APPROVAL)));
    assertThatThrownBy(() -> service.getInt("k")).isInstanceOf(PolicyNotConfiguredException.class)
        .extracting("code").isEqualTo("POLICY_NOT_CONFIGURED");
    assertThat(service.findInt("k")).isEmpty();
  }

  @Test
  void missingRowFailsSafe() {
    when(repository.findById("k")).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.getText("k")).isInstanceOf(PolicyNotConfiguredException.class);
  }

  @Test
  void assumptionAndSourceStatedValuesAreReadTyped() {
    when(repository.findById("k")).thenReturn(Optional.of(setting("72", ApprovalStatus.ASSUMPTION)));
    assertThat(service.getInt("k")).isEqualTo(72);
    assertThat(service.findInt("k")).contains(72);
  }

  @Test
  void unparseableValuesFailSafe() {
    when(repository.findById("k")).thenReturn(Optional.of(setting("abc", ApprovalStatus.SOURCE_STATED)));
    assertThatThrownBy(() -> service.getInt("k")).isInstanceOf(PolicyNotConfiguredException.class);
    assertThatThrownBy(() -> service.getBoolean("k")).isInstanceOf(PolicyNotConfiguredException.class);
    assertThat(service.findInt("k")).isEmpty();
  }

  @Test
  void booleansAreParsed() {
    when(repository.findById("k")).thenReturn(Optional.of(setting("true", ApprovalStatus.SOURCE_STATED)));
    assertThat(service.getBoolean("k")).isTrue();
  }
}
