package com.onboarding.account.repository;

import com.onboarding.account.model.OnboardingDecision;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnboardingDecisionRepository extends JpaRepository<OnboardingDecision, UUID> {
  Optional<OnboardingDecision> findByApplicationIdAndCurrentMarker(UUID applicationId, String marker);

  List<OnboardingDecision> findByApplicationIdOrderByDecidedAtDesc(UUID applicationId);

  List<OnboardingDecision> findByReferralCaseIdOrderByDecidedAtAsc(UUID caseId);

  List<OnboardingDecision> findByIdIn(Collection<UUID> ids);

  List<OnboardingDecision> findByApplicationIdIn(Collection<UUID> applicationIds);
}
