package com.onboarding.account.repository;

import com.onboarding.account.model.ProductTermsVersion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductTermsVersionRepository extends JpaRepository<ProductTermsVersion, UUID> {
  Optional<ProductTermsVersion> findByProductIdAndVersionNumber(UUID productId, String versionNumber);

  Optional<ProductTermsVersion> findByProductIdAndCurrentMarker(UUID productId, String marker);
}
