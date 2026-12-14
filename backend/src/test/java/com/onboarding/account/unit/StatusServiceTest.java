package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;

import com.onboarding.account.dto.status.ApplicationStatusResponse;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ProgressState;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The status DTO is progress only: nothing in its shape can carry a screening match type or a risk rating. */
class StatusServiceTest {

  @Test
  void theStatusShapeHasNoScreeningDetail() {
    List<String> names = Arrays.stream(ApplicationStatusResponse.class.getRecordComponents())
        .map(RecordComponent::getName).toList();
    assertThat(names).contains("identityProgress", "checksProgress", "lifecycleState", "lastUpdatedAt", "replyBy",
        "checksDelayed");
    assertThat(names).noneMatch(n -> n.toLowerCase().contains("risk") || n.toLowerCase().contains("rating")
        || n.toLowerCase().contains("match") || n.toLowerCase().contains("trigger")
        || n.toLowerCase().contains("sanction") || n.toLowerCase().contains("pep"));
  }

  @Test
  void progressStatesAreTheApplicantSafeSet() {
    assertThat(ProgressState.values()).extracting(Enum::name)
        .containsExactly("NOT_STARTED", "IN_PROGRESS", "COMPLETED", "NEEDS_REVIEW");
    assertThat(LifecycleState.valueOf("SCREENING")).isNotNull();
  }
}
