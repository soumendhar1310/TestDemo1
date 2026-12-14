package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.model.LoginOutcome;
import com.onboarding.account.security.LoginRateLimiter;
import com.onboarding.account.service.LoginAttemptService;
import com.onboarding.account.service.PolicyService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoginRateLimiterTest {

  @Mock PolicyService policies;
  @Mock LoginAttemptService attempts;
  LoginRateLimiter limiter;

  @BeforeEach
  void setUp() {
    limiter = new LoginRateLimiter(policies, attempts, Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC));
    lenient().when(policies.getInt(PolicyService.LOGIN_MAX_ATTEMPTS)).thenReturn(5);
    lenient().when(policies.getInt(PolicyService.LOGIN_WINDOW_SECONDS)).thenReturn(900);
  }

  @Test
  void belowTheLimitIsAllowed() {
    when(attempts.countFailures(eq("a@demo.local"), any())).thenReturn(4L);
    when(attempts.countFailuresByAddress(eq("10.0.0.1"), any())).thenReturn(4L);
    assertThat(limiter.isBlocked("a@demo.local", "10.0.0.1")).isFalse();
  }

  @Test
  void failuresForTheLoginNameBlock() {
    when(attempts.countFailures(eq("a@demo.local"), any())).thenReturn(5L);
    assertThat(limiter.isBlocked("a@demo.local", "10.0.0.1")).isTrue();
  }

  @Test
  void failuresFromTheClientAddressBlock() {
    when(attempts.countFailures(eq("a@demo.local"), any())).thenReturn(0L);
    when(attempts.countFailuresByAddress(eq("10.0.0.1"), any())).thenReturn(5L);
    assertThat(limiter.isBlocked("a@demo.local", "10.0.0.1")).isTrue();
  }

  @Test
  void windowStartsWindowSecondsBeforeNow() {
    when(attempts.countFailures(any(), any())).thenReturn(0L);
    when(attempts.countFailuresByAddress(any(), any())).thenReturn(0L);
    limiter.isBlocked("a@demo.local", "10.0.0.1");
    verify(attempts).countFailures("a@demo.local", Instant.parse("2026-01-01T09:45:00Z"));
  }

  @Test
  void recordDelegates() {
    limiter.record("a@demo.local", "10.0.0.1", LoginOutcome.FAILURE);
    verify(attempts).record("a@demo.local", "10.0.0.1", LoginOutcome.FAILURE);
  }
}
