package com.onboarding.account.repository;

import com.onboarding.account.model.BiometricEnrollmentReference;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BiometricEnrollmentReferenceRepository extends JpaRepository<BiometricEnrollmentReference, UUID> {
  Optional<BiometricEnrollmentReference> findByApplicantId(UUID applicantId);
}
