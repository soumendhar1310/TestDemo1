package com.onboarding.account.repository;

import com.onboarding.account.model.LoginAttempt;
import com.onboarding.account.model.LoginOutcome;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

  long countByLoginNameAndOutcomeAndAttemptedAtAfter(String loginName, LoginOutcome outcome, Instant after);

  long countByClientAddressAndOutcomeAndAttemptedAtAfter(String clientAddress, LoginOutcome outcome, Instant after);
}
