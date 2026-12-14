package com.onboarding.account.service;

import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.AuditLog;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.repository.AuditLogRepository;
import com.onboarding.account.util.CorrelationContext;
import com.onboarding.account.util.Masking;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Writes append-only audit rows stamped with the request correlation id. Never receives personal data. */
@Service
public class AuditService {

  public static final String LOGIN = "AUTH_LOGIN";
  public static final String LOGOUT = "AUTH_LOGOUT";

  private final AuditLogRepository repository;
  private final Clock clock;

  public AuditService(AuditLogRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  @Transactional
  public void record(ActorType actorType, String actorId, String action, AuditSeverity severity,
      String entityType, String entityId, AuditOutcome outcome, String detailRedacted) {
    repository.save(new AuditLog(Instant.now(clock).truncatedTo(ChronoUnit.MILLIS), actorType, actorId, action,
        severity, entityType, entityId, CorrelationContext.current(), outcome, detailRedacted));
  }

  public void loginSucceeded(String userId, String principalType) {
    record(ActorType.valueOf(principalType), userId, LOGIN, AuditSeverity.INFO, "user_credential", userId,
        AuditOutcome.SUCCESS, null);
  }

  public void loginFailed(String loginName, String reason) {
    record(ActorType.ANONYMOUS, null, LOGIN, AuditSeverity.WARNING, null, null, AuditOutcome.FAILURE,
        reason + " for " + Masking.loginName(loginName));
  }

  public void loginRateLimited(String loginName) {
    record(ActorType.ANONYMOUS, null, LOGIN, AuditSeverity.WARNING, null, null, AuditOutcome.DENIED,
        "rate limited for " + Masking.loginName(loginName));
  }

  public void loggedOut(String userId, String principalType) {
    record(ActorType.valueOf(principalType), userId, LOGOUT, AuditSeverity.INFO, "session", null,
        AuditOutcome.SUCCESS, null);
  }
}
