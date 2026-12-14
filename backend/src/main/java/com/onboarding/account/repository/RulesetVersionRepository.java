package com.onboarding.account.repository;

import com.onboarding.account.model.RuleDomain;
import com.onboarding.account.model.RulesetVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RulesetVersionRepository extends JpaRepository<RulesetVersion, UUID> {
  Optional<RulesetVersion> findByRuleDomainAndVersionLabel(RuleDomain domain, String label);

  List<RulesetVersion> findByRuleDomainAndActiveTrueOrderByEffectiveFromDesc(RuleDomain domain);
}
