package com.onboarding.account.mapper;

import com.onboarding.account.dto.identity.BiometricEnrollmentReferenceResponse;
import com.onboarding.account.dto.identity.IdentityDocumentResponse;
import com.onboarding.account.dto.identity.IdentityVerificationResponse;
import com.onboarding.account.dto.identity.WorkItemReceipt;
import com.onboarding.account.dto.status.RiskAssessmentResponse;
import com.onboarding.account.dto.status.ScreeningResultResponse;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.BiometricEnrollmentReference;
import com.onboarding.account.model.IdentityDocument;
import com.onboarding.account.model.IdentityVerification;
import com.onboarding.account.model.RiskAssessment;
import com.onboarding.account.model.ScreeningResult;
import com.onboarding.account.model.WorkItem;

public final class IdentityMapper {

  private IdentityMapper() {}

  public static IdentityVerificationResponse toResponse(IdentityVerification v) {
    return new IdentityVerificationResponse(v.getId(), v.getApplicationId(), v.getVerificationResult(),
        v.getVerifiedAt(), v.getMethod(), v.getProviderReference(), v.getFailureClassification());
  }

  public static IdentityDocumentResponse toResponse(IdentityDocument d) {
    return new IdentityDocumentResponse(d.getId(), d.getIdentityVerificationId(), d.getDocumentType(),
        d.getExpiryDate(), d.getCaptureReference(), d.getValidationStatus(), d.getCapturedAt());
  }

  public static BiometricEnrollmentReferenceResponse toResponse(BiometricEnrollmentReference b) {
    return new BiometricEnrollmentReferenceResponse(b.getId(), b.getApplicantId(), b.getEnrolmentStatus(),
        b.getSecureStoreReference(), b.getRecordedAt());
  }

  public static WorkItemReceipt toReceipt(WorkItem w, Application application) {
    return new WorkItemReceipt(w.getId(), w.getWorkType(), w.getWorkStatus(), application.getId(),
        application.getLifecycleState(), w.getCorrelationId(), w.getCreatedAt());
  }

  public static ScreeningResultResponse toResponse(ScreeningResult r) {
    return new ScreeningResultResponse(r.getId(), r.getScreeningType(), r.getMatchOutcome(), r.getResultStatus(),
        r.getProviderReference(), r.getScreenedAt());
  }

  public static RiskAssessmentResponse toResponse(RiskAssessment r) {
    return new RiskAssessmentResponse(r.getId(), r.getRiskRating(), r.getRiskScore(), r.isRequiresEdd(),
        r.getAssessedAt());
  }
}
