package com.onboarding.account.service;

import com.onboarding.account.model.AuthSession;
import com.onboarding.account.repository.AuthSessionRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates, validates, touches and revokes session rows. {@code authenticate} is deliberately not one transaction:
 * the read and the throttled activity write are separate short transactions (SQLite has a single writer).
 */
@Service
public class SessionService {

  private final AuthSessionRepository sessions;
  private final UserAccountService accounts;
  private final PolicyService policies;
  private final Clock clock;

  public SessionService(AuthSessionRepository sessions, UserAccountService accounts, PolicyService policies,
      Clock clock) {
    this.sessions = sessions;
    this.accounts = accounts;
    this.policies = policies;
    this.clock = clock;
  }

  @Transactional
  public AuthSession open(UUID sessionId, UUID userId, String token, Instant issuedAt, Instant expiresAt,
      String clientAddress, String correlationId) {
    return sessions.save(new AuthSession(sessionId, userId, TokenHasher.sha256Hex(token), issuedAt, expiresAt,
        clientAddress, correlationId));
  }

  public Optional<CurrentUser> authenticate(String tokenHash, UUID userId, UUID sessionId) {
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    Optional<AuthSession> found = sessions.findByTokenHash(tokenHash);
    if (found.isEmpty()) {
      return Optional.empty();
    }
    AuthSession session = found.get();
    if (!session.getId().equals(sessionId) || !session.getUserId().equals(userId)
        || !TokenHasher.constantTimeEquals(session.getTokenHash(), tokenHash)
        || session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)) {
      return Optional.empty();
    }
    Optional<Integer> inactivity = policies.findInt(PolicyService.SESSION_INACTIVITY_MINUTES);
    if (inactivity.isPresent()
        && session.getLastActivityAt().plus(Duration.ofMinutes(inactivity.get())).isBefore(now)) {
      return Optional.empty();
    }
    Optional<CurrentUser> user = accounts.currentUser(userId, sessionId);
    if (user.isPresent()) {
      int throttle = policies.findInt(PolicyService.SESSION_ACTIVITY_THROTTLE_SECONDS).orElse(60);
      if (session.getLastActivityAt().plusSeconds(throttle).isBefore(now)) {
        touch(sessionId, now);
      }
    }
    return user;
  }

  @Transactional
  public void touch(UUID sessionId, Instant at) {
    sessions.touch(sessionId, at);
  }

  @Transactional
  public void revoke(UUID sessionId) {
    sessions.findById(sessionId).ifPresent(s -> s.revoke(Instant.now(clock).truncatedTo(ChronoUnit.MILLIS)));
  }
}
