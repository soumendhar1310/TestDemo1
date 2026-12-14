package com.onboarding.account.service;

import static com.onboarding.account.model.LifecycleState.ABANDONED;
import static com.onboarding.account.model.LifecycleState.ACCOUNT_OPENED;
import static com.onboarding.account.model.LifecycleState.APPROVED;
import static com.onboarding.account.model.LifecycleState.DECLINED;
import static com.onboarding.account.model.LifecycleState.DETAILS_CAPTURED;
import static com.onboarding.account.model.LifecycleState.IDENTITY_PENDING;
import static com.onboarding.account.model.LifecycleState.MANUAL_REVIEW;
import static com.onboarding.account.model.LifecycleState.SCREENING;

import com.onboarding.account.exception.ApiException;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.LifecycleState;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * The one authority for lifecycle transitions (API specification section 6). Any other transition is rejected
 * with {@code INVALID_STATE_TRANSITION}; terminal states have no way out.
 */
@Component
public class LifecycleStateMachine {

  public static final String INVALID_STATE_TRANSITION = "INVALID_STATE_TRANSITION";

  private static final Map<LifecycleState, Set<LifecycleState>> TRANSITIONS = transitions();

  private final Clock clock;

  public LifecycleStateMachine(Clock clock) {
    this.clock = clock;
  }

  private static Map<LifecycleState, Set<LifecycleState>> transitions() {
    Map<LifecycleState, Set<LifecycleState>> m = new EnumMap<>(LifecycleState.class);
    m.put(LifecycleState.STARTED, Set.of(DETAILS_CAPTURED, ABANDONED));
    m.put(DETAILS_CAPTURED, Set.of(IDENTITY_PENDING, ABANDONED));
    m.put(IDENTITY_PENDING, Set.of(SCREENING, MANUAL_REVIEW, ABANDONED));
    m.put(SCREENING, Set.of(APPROVED, MANUAL_REVIEW, ABANDONED));
    m.put(MANUAL_REVIEW, Set.of(APPROVED, DECLINED, ABANDONED));
    m.put(APPROVED, Set.of(ACCOUNT_OPENED, ABANDONED));
    m.put(ACCOUNT_OPENED, Set.of());
    m.put(DECLINED, Set.of());
    m.put(ABANDONED, Set.of());
    return m;
  }

  public boolean isTerminal(LifecycleState state) {
    return state.isTerminal();
  }

  public boolean canTransition(LifecycleState from, LifecycleState to) {
    return TRANSITIONS.get(from).contains(to);
  }

  /** Moves the application, or throws {@code INVALID_STATE_TRANSITION} (409) when the edge does not exist. */
  public Application transition(Application application, LifecycleState target, String actor) {
    LifecycleState from = application.getLifecycleState();
    if (!canTransition(from, target)) {
      throw new ApiException(409, INVALID_STATE_TRANSITION,
          "The application cannot move from " + from + " to " + target);
    }
    application.applyState(target, Instant.now(clock).truncatedTo(ChronoUnit.MILLIS), actor);
    return application;
  }
}
