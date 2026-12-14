package com.onboarding.account.repository;

import com.onboarding.account.model.BasicAccountOffer;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BasicAccountOfferRepository extends JpaRepository<BasicAccountOffer, UUID> {
  Optional<BasicAccountOffer> findByDecisionId(UUID decisionId);
}
