package com.onboarding.account.adapter;

import com.onboarding.account.model.DocumentType;
import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import java.time.LocalDate;
import java.util.UUID;

/** The digital identity provider, with the fallback document route. No vendor is selected. */
public interface IdentityProviderPort {

  /** Only what the provider needs; document content is never passed, only its type, expiry and reference. */
  record VerifyRequest(UUID applicationId, String applicantEmail, IdentityMethod method, DocumentType documentType,
      LocalDate documentExpiry, String captureReference, LocalDate today) {}

  record VerifyResult(IdentityResult result, String providerReference, String evidenceReference,
      String failureClassification) {}

  /** Throws any runtime exception when the provider cannot answer; callers treat that as UNAVAILABLE. */
  VerifyResult verify(VerifyRequest request);
}
