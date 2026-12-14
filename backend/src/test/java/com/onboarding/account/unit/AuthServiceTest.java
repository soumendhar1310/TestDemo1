package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.dto.auth.LoginResponse;
import com.onboarding.account.dto.auth.PrincipalResponse;
import com.onboarding.account.exception.RateLimitedException;
import com.onboarding.account.exception.UnauthenticatedException;
import com.onboarding.account.model.LoginOutcome;
import com.onboarding.account.model.UserCredential;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.security.JwtService;
import com.onboarding.account.security.LoginRateLimiter;
import com.onboarding.account.service.AuditService;
import com.onboarding.account.service.AuthService;
import com.onboarding.account.service.SessionService;
import com.onboarding.account.service.UserAccountService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  static final String HASH = "$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789a";

  @Mock UserAccountService accounts;
  @Mock SessionService sessions;
  @Mock LoginRateLimiter limiter;
  @Mock AuditService audit;
  JwtService jwt;
  AuthService service;
  final Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
  final UUID userId = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    AppProperties props = new AppProperties("test", true,
        new AppProperties.Jwt("0123456789abcdef0123456789abcdef", 60, "test"),
        new AppProperties.Seed(false, null, null, null, null), new AppProperties.Adapters("sandbox"),
        new AppProperties.WorkItems(2000, 1, 10, 300));
    jwt = new JwtService(props, clock);
    when(accounts.encode(anyString())).thenReturn(HASH);
    service = new AuthService(accounts, sessions, jwt, limiter, audit, props, clock);
  }

  private UserCredential credential() {
    return UserCredential.forApplicant(userId, "a@demo.local", UUID.randomUUID(), HASH);
  }

  @Test
  void successfulLoginIssuesAJwtWithExpiryAndOpensASession() {
    UserCredential c = credential();
    when(limiter.isBlocked("a@demo.local", "10.0.0.1")).thenReturn(false);
    when(accounts.findByLoginName("a@demo.local")).thenReturn(Optional.of(c));
    when(accounts.matches("pw", HASH)).thenReturn(true);
    CurrentUser user = new CurrentUser(userId, UUID.randomUUID(), "a@demo.local", "APPLICANT", UUID.randomUUID(),
        Set.of("APPLICANT"));
    when(accounts.currentUser(eq(userId), any())).thenReturn(Optional.of(user));
    when(accounts.principal(user)).thenReturn(
        new PrincipalResponse(userId, "a@demo.local", "APPLICANT", "A", null, null, List.of("APPLICANT")));

    LoginResponse response = service.login("  A@Demo.Local ", "pw", "10.0.0.1");

    assertThat(response.tokenType()).isEqualTo("Bearer");
    assertThat(response.expiresAt()).isEqualTo(Instant.parse("2026-01-01T11:00:00Z"));
    assertThat(jwt.parse(response.token())).isPresent();
    verify(sessions).open(any(), eq(userId), eq(response.token()), any(), eq(response.expiresAt()), eq("10.0.0.1"), any());
    verify(limiter).record("a@demo.local", "10.0.0.1", LoginOutcome.SUCCESS);
    verify(audit).loginSucceeded(userId.toString(), "APPLICANT");
  }

  @Test
  void wrongPasswordIsGenericAndRecorded() {
    when(accounts.findByLoginName("a@demo.local")).thenReturn(Optional.of(credential()));
    when(accounts.matches("bad", HASH)).thenReturn(false);
    assertThatThrownBy(() -> service.login("a@demo.local", "bad", "10.0.0.1"))
        .isInstanceOf(UnauthenticatedException.class);
    verify(limiter).record("a@demo.local", "10.0.0.1", LoginOutcome.FAILURE);
    verify(audit).loginFailed(eq("a@demo.local"), anyString());
    verify(sessions, never()).open(any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void unknownLoginStillComparesAgainstADummyHash() {
    when(accounts.findByLoginName("nobody@demo.local")).thenReturn(Optional.empty());
    when(accounts.matches("pw", HASH)).thenReturn(true);
    assertThatThrownBy(() -> service.login("nobody@demo.local", "pw", "10.0.0.1"))
        .isInstanceOf(UnauthenticatedException.class);
    verify(accounts).matches("pw", HASH);
  }

  @Test
  void disabledCredentialCannotLogIn() {
    UserCredential c = credential();
    c.disable();
    when(accounts.findByLoginName("a@demo.local")).thenReturn(Optional.of(c));
    when(accounts.matches("pw", HASH)).thenReturn(true);
    assertThatThrownBy(() -> service.login("a@demo.local", "pw", "10.0.0.1"))
        .isInstanceOf(UnauthenticatedException.class);
  }

  @Test
  void rateLimitedLoginIsDeniedBeforeAnyPasswordCheck() {
    when(limiter.isBlocked("a@demo.local", "10.0.0.1")).thenReturn(true);
    assertThatThrownBy(() -> service.login("a@demo.local", "pw", "10.0.0.1"))
        .isInstanceOf(RateLimitedException.class);
    verify(limiter).record("a@demo.local", "10.0.0.1", LoginOutcome.RATE_LIMITED);
    verify(audit).loginRateLimited("a@demo.local");
    verify(accounts, never()).findByLoginName(anyString());
  }

  @Test
  void logoutRevokesTheSessionAndAudits() {
    UUID sessionId = UUID.randomUUID();
    CurrentUser user = new CurrentUser(userId, sessionId, "a@demo.local", "APPLICANT", UUID.randomUUID(), Set.of());
    service.logout(user);
    verify(sessions).revoke(sessionId);
    verify(audit).loggedOut(userId.toString(), "APPLICANT");
  }
}
