package com.onboarding.account.repository;

import com.onboarding.account.model.ReferralCaseAssignment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferralCaseAssignmentRepository extends JpaRepository<ReferralCaseAssignment, UUID> {
  Optional<ReferralCaseAssignment> findByReferralCaseIdAndActiveMarker(UUID caseId, String marker);

  java.util.List<ReferralCaseAssignment> findByReferralCaseIdOrderByAssignedAtAsc(UUID caseId);

  java.util.List<ReferralCaseAssignment> findByAnalystIdAndActiveMarker(UUID analystId, String marker);

  java.util.List<ReferralCaseAssignment> findByReferralCaseIdInAndActiveMarker(java.util.Collection<UUID> caseIds, String marker);
}
