package com.onboarding.account.service;

import com.onboarding.account.dto.terms.CurrentTermsResponse;
import com.onboarding.account.dto.terms.DisclosureRef;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.model.DisclosureVersion;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.repository.DisclosureVersionRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.ProductTermsDisclosureRepository;
import com.onboarding.account.repository.ProductTermsVersionRepository;
import com.onboarding.account.security.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The single CURRENT terms version of a product with its ordered disclosures. */
@Service
@Transactional(readOnly = true)
public class TermsService {

  private final ProductRepository products;
  private final ProductTermsVersionRepository terms;
  private final ProductTermsDisclosureRepository termsDisclosures;
  private final DisclosureVersionRepository disclosures;

  public TermsService(ProductRepository products, ProductTermsVersionRepository terms,
      ProductTermsDisclosureRepository termsDisclosures, DisclosureVersionRepository disclosures) {
    this.products = products;
    this.terms = terms;
    this.termsDisclosures = termsDisclosures;
    this.disclosures = disclosures;
  }

  public CurrentTermsResponse currentTerms(UUID productId, CurrentUser user) {
    if (!user.isApplicant()) {
      throw new ForbiddenException("Terms are shown to applicants");
    }
    products.findById(productId).orElseThrow(() -> new NotFoundException("Product not found"));
    ProductTermsVersion v = current(productId);
    List<DisclosureRef> refs = termsDisclosures.findByTermsVersionIdOrderByDisplayOrderAsc(v.getId()).stream()
        .map(t -> {
          DisclosureVersion d = disclosures.findById(t.getDisclosureVersionId()).orElseThrow();
          return new DisclosureRef(d.getId(), d.getDisclosureKind(), d.getTitle(), d.getVersionLabel(),
              t.getDisplayOrder(), t.isRequired(), d.getArtifactReference());
        }).toList();
    return new CurrentTermsResponse(v.getId(), productId, v.getVersionNumber(), v.getEffectiveFrom(),
        v.getEffectiveTo(), v.getTermsArtifactReference(), refs);
  }

  public ProductTermsVersion current(UUID productId) {
    return terms.findByProductIdAndCurrentMarker(productId, "CURRENT")
        .orElseThrow(() -> new NotFoundException("No current terms for this product"));
  }
}
