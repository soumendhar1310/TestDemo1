package com.onboarding.account.service;

import com.onboarding.account.model.LoginAttempt;
import com.onboarding.account.model.LoginOutcome;
import com.onboarding.account.repository.LoginAttemptRepository;
import com.onboarding.account.util.CorrelationContext;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginAttemptService {

  private final LoginAttemptRepository repository;
  private final Clock clock;

  public LoginAttemptService(LoginAttemptRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  @Transactional
  public void record(String loginName, String clientAddress, LoginOutcome outcome) {
    repository.save(new LoginAttempt(loginName, clientAddress, Instant.now(clock).truncatedTo(ChronoUnit.MILLIS),
        outcome, CorrelationContext.current()));
  }

  @Transactional(readOnly = true)
  public long countFailures(String loginName, Instant since) {
    return repository.countByLoginNameAndOutcomeAndAttemptedAtAfter(loginName, LoginOutcome.FAILURE, since);
  }

  @Transactional(readOnly = true)
  public long countFailuresByAddress(String clientAddress, Instant since) {
    return repository.countByClientAddressAndOutcomeAndAttemptedAtAfter(clientAddress, LoginOutcome.FAILURE, since);
  }
}
