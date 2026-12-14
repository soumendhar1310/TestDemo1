package com.onboarding.account.repository;

import com.onboarding.account.model.DeclineReason;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeclineReasonRepository extends JpaRepository<DeclineReason, UUID> {
  List<DeclineReason> findByDecisionIdOrderByDisplayOrderAsc(UUID decisionId);
}
