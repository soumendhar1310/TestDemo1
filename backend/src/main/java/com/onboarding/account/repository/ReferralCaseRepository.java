package com.onboarding.account.repository;

import com.onboarding.account.model.ReferralCase;
import com.onboarding.account.model.ReferralTrigger;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferralCaseRepository extends JpaRepository<ReferralCase, UUID>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<ReferralCase> {
  List<ReferralCase> findByIdIn(java.util.Collection<UUID> ids);

  Optional<ReferralCase> findByApplicationIdAndTriggerTypeAndOpenMarker(UUID applicationId, ReferralTrigger trigger,
      String marker);

  List<ReferralCase> findByApplicationIdAndOpenMarker(UUID applicationId, String marker);

  Optional<ReferralCase> findByCaseReference(String caseReference);

  List<ReferralCase> findByApplicationIdOrderByCreatedAtAsc(UUID applicationId);

  List<ReferralCase> findByCaseReferenceStartingWith(String prefix);
}
