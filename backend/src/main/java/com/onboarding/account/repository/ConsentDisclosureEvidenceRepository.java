package com.onboarding.account.repository;

import com.onboarding.account.model.ConsentDisclosureEvidence;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentDisclosureEvidenceRepository extends JpaRepository<ConsentDisclosureEvidence, UUID> {
  List<ConsentDisclosureEvidence> findByConsentIdOrderByPresentedAtAsc(UUID consentId);
}
