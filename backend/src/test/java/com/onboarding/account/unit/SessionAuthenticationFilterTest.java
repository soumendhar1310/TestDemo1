package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.config.AppProperties;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.security.JwtService;
import com.onboarding.account.security.SessionAuthenticationFilter;
import com.onboarding.account.service.SessionService;
import com.onboarding.account.util.TokenHasher;
import jakarta.servlet.FilterChain;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class SessionAuthenticationFilterTest {

  final Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
  JwtService jwt;
  SessionService sessions;
  SessionAuthenticationFilter filter;
  FilterChain chain;
  final UUID userId = UUID.randomUUID();
  final UUID sessionId = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    SecurityContextHolder.clearContext();
    AppProperties props = new AppProperties("test", true,
        new AppProperties.Jwt("0123456789abcdef0123456789abcdef", 60, "test"),
        new AppProperties.Seed(false, null, null, null, null), new AppProperties.Adapters("sandbox"),
        new AppProperties.WorkItems(2000, 1, 10, 300));
    jwt = new JwtService(props, clock);
    sessions = mock(SessionService.class);
    chain = mock(FilterChain.class);
    filter = new SessionAuthenticationFilter(jwt, sessions);
  }

  @AfterEach
  void tearDown() {
    SecurityContextHolder.clearContext();
  }

  private MockHttpServletRequest bearer(String token) {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer " + token);
    return request;
  }

  @Test
  void validTokenWithLiveSessionAuthenticates() throws Exception {
    String token = jwt.issue(userId, sessionId, clock.instant(), clock.instant().plusSeconds(600));
    CurrentUser user = new CurrentUser(userId, sessionId, "a@demo.local", "ANALYST", UUID.randomUUID(),
        Set.of("ONBOARDING_ANALYST"));
    when(sessions.authenticate(TokenHasher.sha256Hex(token), userId, sessionId)).thenReturn(Optional.of(user));

    filter.doFilter(bearer(token), new MockHttpServletResponse(), chain);

    var auth = SecurityContextHolder.getContext().getAuthentication();
    assertThat(auth.getPrincipal()).isEqualTo(user);
    assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_ONBOARDING_ANALYST");
    verify(chain).doFilter(any(), any());
  }

  @Test
  void revokedOrExpiredSessionLeavesTheRequestAnonymous() throws Exception {
    String token = jwt.issue(userId, sessionId, clock.instant(), clock.instant().plusSeconds(600));
    when(sessions.authenticate(any(), any(), any())).thenReturn(Optional.empty());
    filter.doFilter(bearer(token), new MockHttpServletResponse(), chain);
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    verify(chain).doFilter(any(), any());
  }

  @Test
  void tamperedTokenNeverReachesTheSessionLookup() throws Exception {
    String token = jwt.issue(userId, sessionId, clock.instant(), clock.instant().plusSeconds(600));
    filter.doFilter(bearer(token.substring(0, token.length() - 3) + "abc"), new MockHttpServletResponse(), chain);
    verify(sessions, never()).authenticate(any(), any(), any());
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  void expiredTokenIsRejected() throws Exception {
    String token = jwt.issue(userId, sessionId, clock.instant().minusSeconds(7200), clock.instant().minusSeconds(3600));
    filter.doFilter(bearer(token), new MockHttpServletResponse(), chain);
    verify(sessions, never()).authenticate(any(), any(), any());
  }

  @Test
  void requestWithoutBearerHeaderPassesThrough() throws Exception {
    filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
    verify(chain).doFilter(any(), any());
    verify(sessions, never()).authenticate(any(), any(), any());
  }
}
