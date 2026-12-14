package com.onboarding.account.repository;

import com.onboarding.account.model.RiskAssessment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, UUID> {
  Optional<RiskAssessment> findByApplicationIdAndCurrentMarker(UUID applicationId, String marker);

  Optional<RiskAssessment> findByApplicationIdAndRunReference(UUID applicationId, String runReference);
}
