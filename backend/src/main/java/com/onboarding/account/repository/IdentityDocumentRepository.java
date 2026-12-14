package com.onboarding.account.repository;

import com.onboarding.account.model.IdentityDocument;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdentityDocumentRepository extends JpaRepository<IdentityDocument, UUID> {
  List<IdentityDocument> findByIdentityVerificationIdOrderByCapturedAtAsc(UUID verificationId);
}
