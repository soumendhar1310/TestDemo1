package com.onboarding.account.repository;

import com.onboarding.account.model.EligibilityAssessment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EligibilityAssessmentRepository extends JpaRepository<EligibilityAssessment, UUID> {
  Optional<EligibilityAssessment> findByApplicationIdAndCurrentMarker(UUID applicationId, String marker);

  long countByApplicationId(UUID applicationId);
}
