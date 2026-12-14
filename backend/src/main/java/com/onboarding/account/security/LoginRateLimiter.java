package com.onboarding.account.security;

import com.onboarding.account.model.LoginOutcome;
import com.onboarding.account.service.LoginAttemptService;
import com.onboarding.account.service.PolicyService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

/**
 * Blocks a login when recent failures for the login name, or for the client address, reach the policy limit.
 * State lives in {@code login_attempt}, so it survives restarts and needs no reset between tests.
 */
@Component
public class LoginRateLimiter {

  private final PolicyService policies;
  private final LoginAttemptService attempts;
  private final Clock clock;

  public LoginRateLimiter(PolicyService policies, LoginAttemptService attempts, Clock clock) {
    this.policies = policies;
    this.attempts = attempts;
    this.clock = clock;
  }

  public boolean isBlocked(String loginName, String clientAddress) {
    int max = policies.getInt(PolicyService.LOGIN_MAX_ATTEMPTS);
    int windowSeconds = policies.getInt(PolicyService.LOGIN_WINDOW_SECONDS);
    Instant since = Instant.now(clock).minus(Duration.ofSeconds(windowSeconds));
    return attempts.countFailures(loginName, since) >= max
        || attempts.countFailuresByAddress(clientAddress, since) >= max;
  }

  public void record(String loginName, String clientAddress, LoginOutcome outcome) {
    attempts.record(loginName, clientAddress, outcome);
  }
}
