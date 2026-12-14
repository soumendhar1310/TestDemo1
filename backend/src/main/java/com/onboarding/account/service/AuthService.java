package com.onboarding.account.service;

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
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Login, logout and identity. Not transactional itself: attempt and audit rows for a failed login must commit
 * even though the login then fails, so every collaborator call is its own short transaction.
 */
@Service
public class AuthService {

  private static final String GENERIC_FAILURE = "Invalid login name or password";

  private final UserAccountService accounts;
  private final SessionService sessions;
  private final JwtService jwt;
  private final LoginRateLimiter limiter;
  private final AuditService audit;
  private final AppProperties properties;
  private final Clock clock;
  private final String dummyHash;

  public AuthService(UserAccountService accounts, SessionService sessions, JwtService jwt, LoginRateLimiter limiter,
      AuditService audit, AppProperties properties, Clock clock) {
    this.accounts = accounts;
    this.sessions = sessions;
    this.jwt = jwt;
    this.limiter = limiter;
    this.audit = audit;
    this.properties = properties;
    this.clock = clock;
    this.dummyHash = accounts.encode(UUID.randomUUID().toString());
  }

  public LoginResponse login(String rawLoginName, String password, String clientAddress) {
    String loginName = rawLoginName.trim().toLowerCase(java.util.Locale.ROOT);
    if (limiter.isBlocked(loginName, clientAddress)) {
      limiter.record(loginName, clientAddress, LoginOutcome.RATE_LIMITED);
      audit.loginRateLimited(loginName);
      throw new RateLimitedException("Too many login attempts; try again later");
    }
    Optional<UserCredential> found = accounts.findByLoginName(loginName);
    // Always run one bcrypt comparison so timing does not reveal whether the login exists.
    boolean passwordOk = accounts.matches(password, found.map(UserCredential::getPasswordHash).orElse(dummyHash));
    if (found.isEmpty() || !passwordOk || !found.get().isActive()) {
      limiter.record(loginName, clientAddress, LoginOutcome.FAILURE);
      audit.loginFailed(loginName, "invalid credentials");
      throw new UnauthenticatedException(GENERIC_FAILURE);
    }
    UserCredential credential = found.get();
    LoginResponse response = openSession(credential, clientAddress);
    limiter.record(loginName, clientAddress, LoginOutcome.SUCCESS);
    return response;
  }

  /**
   * Issues a session for an already-verified credential (login, registration at start, resume). Runs in the
   * caller's transaction when there is one, so a rolled-back start leaves no session row behind.
   */
  public LoginResponse openSession(UserCredential credential, String clientAddress) {
    Instant issuedAt = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    Instant expiresAt = issuedAt.plus(Duration.ofMinutes(properties.jwt().ttlMinutes()));
    UUID sessionId = UUID.randomUUID();
    String token = jwt.issue(credential.getId(), sessionId, issuedAt, expiresAt);
    sessions.open(sessionId, credential.getId(), token, issuedAt, expiresAt, clientAddress,
        CorrelationContext.current());
    audit.loginSucceeded(credential.getId().toString(), credential.getPrincipalType().name());
    CurrentUser user = accounts.currentUser(credential.getId(), sessionId).orElseThrow();
    return new LoginResponse(token, "Bearer", expiresAt, accounts.principal(user));
  }

  public void logout(CurrentUser user) {
    sessions.revoke(user.sessionId());
    audit.loggedOut(user.userId().toString(), user.principalType());
  }

  public PrincipalResponse me(CurrentUser user) {
    return accounts.principal(user);
  }
}
