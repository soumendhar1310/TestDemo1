package com.onboarding.account.repository;

import com.onboarding.account.model.ProductTermsDisclosure;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductTermsDisclosureRepository extends JpaRepository<ProductTermsDisclosure, UUID> {
  List<ProductTermsDisclosure> findByTermsVersionIdOrderByDisplayOrderAsc(UUID termsVersionId);
}
