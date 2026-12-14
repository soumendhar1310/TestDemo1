package com.onboarding.account.repository;

import com.onboarding.account.model.DisclosureKind;
import com.onboarding.account.model.DisclosureVersion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisclosureVersionRepository extends JpaRepository<DisclosureVersion, UUID> {
  Optional<DisclosureVersion> findByProductIdAndDisclosureKindAndVersionLabel(UUID productId, DisclosureKind kind,
      String versionLabel);
}
