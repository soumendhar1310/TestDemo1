package com.onboarding.account.repository;

import com.onboarding.account.model.OnboardingAnalyst;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OnboardingAnalystRepository extends JpaRepository<OnboardingAnalyst, UUID> {
  Optional<OnboardingAnalyst> findByStaffSubjectReference(String staffSubjectReference);
}
