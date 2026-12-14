package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.onboarding.account.exception.ApiException;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.service.LifecycleStateMachine;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LifecycleStateMachineTest {

  private static final Instant NOW = Instant.parse("2025-12-09T10:00:00Z");
  private final LifecycleStateMachine machine = new LifecycleStateMachine(Clock.fixed(NOW, ZoneOffset.UTC));

  /** API specification section 6, plus abandonment from any non-terminal state. */
  private static final Map<LifecycleState, Set<LifecycleState>> ALLOWED = Map.of(
      LifecycleState.STARTED, Set.of(LifecycleState.DETAILS_CAPTURED, LifecycleState.ABANDONED),
      LifecycleState.DETAILS_CAPTURED, Set.of(LifecycleState.IDENTITY_PENDING, LifecycleState.ABANDONED),
      LifecycleState.IDENTITY_PENDING,
      Set.of(LifecycleState.SCREENING, LifecycleState.MANUAL_REVIEW, LifecycleState.ABANDONED),
      LifecycleState.SCREENING, Set.of(LifecycleState.APPROVED, LifecycleState.MANUAL_REVIEW, LifecycleState.ABANDONED),
      LifecycleState.MANUAL_REVIEW, Set.of(LifecycleState.APPROVED, LifecycleState.DECLINED, LifecycleState.ABANDONED),
      LifecycleState.APPROVED, Set.of(LifecycleState.ACCOUNT_OPENED, LifecycleState.ABANDONED),
      LifecycleState.ACCOUNT_OPENED, Set.of(),
      LifecycleState.DECLINED, Set.of(),
      LifecycleState.ABANDONED, Set.of());

  @Test
  void everyPairIsAllowedExactlyWhenTheSpecificationListsIt() {
    for (LifecycleState from : LifecycleState.values()) {
      for (LifecycleState to : LifecycleState.values()) {
        assertThat(machine.canTransition(from, to)).as("%s -> %s", from, to)
            .isEqualTo(ALLOWED.get(from).contains(to));
      }
    }
  }

  @Test
  void anIllegalTransitionIsRejectedWithTheStableCode() {
    Application application = started();
    assertThatThrownBy(() -> machine.transition(application, LifecycleState.APPROVED, "t"))
        .isInstanceOfSatisfying(ApiException.class, e -> {
          assertThat(e.getCode()).isEqualTo("INVALID_STATE_TRANSITION");
          assertThat(e.getStatus()).isEqualTo(409);
        });
    assertThat(application.getLifecycleState()).isEqualTo(LifecycleState.STARTED);
  }

  @Test
  void aLegalTransitionMovesTheStateAndKeepsTheApplicationActive() {
    Application application = started();
    machine.transition(application, LifecycleState.DETAILS_CAPTURED, "t");
    assertThat(application.getLifecycleState()).isEqualTo(LifecycleState.DETAILS_CAPTURED);
    assertThat(application.getActiveMarker()).isEqualTo("ACTIVE");
    assertThat(application.getTerminalAt()).isNull();
  }

  @Test
  void aTerminalStateClearsTheActiveMarkerAndSetsTheTerminalTime() {
    Application application = started();
    machine.transition(application, LifecycleState.ABANDONED, "t");
    assertThat(application.getActiveMarker()).isNull();
    assertThat(application.getTerminalAt()).isEqualTo(NOW);
    assertThat(machine.isTerminal(LifecycleState.ABANDONED)).isTrue();
    assertThat(machine.isTerminal(LifecycleState.APPROVED)).isFalse();
    assertThatThrownBy(() -> machine.transition(application, LifecycleState.STARTED, "t"))
        .isInstanceOf(ApiException.class);
  }

  private static Application started() {
    return Application.start(UUID.randomUUID(), "APP-00000001", UUID.randomUUID(), UUID.randomUUID(), NOW, "t");
  }
}
