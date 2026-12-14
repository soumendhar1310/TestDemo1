package com.onboarding.account.repository;

import com.onboarding.account.model.ConfirmationOfPayeeResult;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfirmationOfPayeeResultRepository extends JpaRepository<ConfirmationOfPayeeResult, UUID> {
  Optional<ConfirmationOfPayeeResult> findByPayeeIdAndCurrentMarker(UUID payeeId, String marker);

  Optional<ConfirmationOfPayeeResult> findById(UUID id);
}
