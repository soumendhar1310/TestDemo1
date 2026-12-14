package com.onboarding.account.dto.referral;

import com.onboarding.account.model.CaseStatus;
import com.onboarding.account.model.ReferralTrigger;
import java.time.Instant;
import java.util.UUID;

public record ReferralCaseSummary(
    UUID id, String caseReference, UUID applicationId, ReferralTrigger trigger, CaseStatus caseStatus,
    Instant decisionTargetAt, UUID currentAnalystId, boolean consentedVulnerabilityMarker, Instant createdAt, long version) {}
