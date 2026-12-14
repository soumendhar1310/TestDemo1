package com.onboarding.account.adapter;

import com.onboarding.account.model.IdentityMethod;
import com.onboarding.account.model.IdentityResult;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Deterministic stand-in chosen by the applicant email prefix: {@code idfail.} fails, {@code unavail.} is
 * unavailable for the digital route (the document fallback still works). An expired document always fails.
 */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxIdentityProviderAdapter implements IdentityProviderPort {

  public static final String FAIL_PREFIX = "idfail.";
  public static final String UNAVAILABLE_PREFIX = "unavail.";

  @Override
  public VerifyResult verify(VerifyRequest request) {
    String local = localPart(request.applicantEmail());
    String reference = "SBX-ID-" + request.applicationId().toString().substring(0, 8);
    if (request.method() == IdentityMethod.DOCUMENT) {
      if (request.documentExpiry() != null && !request.documentExpiry().isAfter(request.today())) {
        return new VerifyResult(IdentityResult.FAILED, reference, null, "DOCUMENT_EXPIRED");
      }
      if (local.startsWith(FAIL_PREFIX)) {
        return new VerifyResult(IdentityResult.FAILED, reference, null, "DOCUMENT_NOT_MATCHED");
      }
      return new VerifyResult(IdentityResult.PASSED, reference, "sandbox-document/" + reference, null);
    }
    if (local.startsWith(UNAVAILABLE_PREFIX)) {
      return new VerifyResult(IdentityResult.UNAVAILABLE, reference, null, "PROVIDER_UNAVAILABLE");
    }
    if (local.startsWith(FAIL_PREFIX)) {
      return new VerifyResult(IdentityResult.FAILED, reference, null, "FACE_MATCH_FAILED");
    }
    return new VerifyResult(IdentityResult.PASSED, reference, "sandbox-digital/" + reference, null);
  }

  static String localPart(String email) {
    if (email == null) {
      return "";
    }
    int at = email.indexOf('@');
    return (at < 0 ? email : email.substring(0, at)).toLowerCase(Locale.ROOT);
  }
}
