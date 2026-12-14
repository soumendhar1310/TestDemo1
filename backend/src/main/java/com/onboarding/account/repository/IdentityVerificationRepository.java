package com.onboarding.account.repository;

import com.onboarding.account.model.IdentityVerification;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdentityVerificationRepository extends JpaRepository<IdentityVerification, UUID> {
  Optional<IdentityVerification> findByApplicationIdAndCurrentMarker(UUID applicationId, String marker);
}
