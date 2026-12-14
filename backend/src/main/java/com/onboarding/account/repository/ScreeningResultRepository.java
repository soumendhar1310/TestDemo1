package com.onboarding.account.repository;

import com.onboarding.account.model.ScreeningResult;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScreeningResultRepository extends JpaRepository<ScreeningResult, UUID> {
  List<ScreeningResult> findByApplicationIdAndRunReference(UUID applicationId, String runReference);

  Optional<ScreeningResult> findFirstByApplicationIdOrderByScreenedAtDescIdDesc(UUID applicationId);

  List<ScreeningResult> findByApplicationId(UUID applicationId);
}
