package com.onboarding.account.dto.referral;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record AssignReferralRequest(
    @NotNull UUID analystId, @Size(max = 300) String assignmentReason, @NotNull Long caseVersion) {}
