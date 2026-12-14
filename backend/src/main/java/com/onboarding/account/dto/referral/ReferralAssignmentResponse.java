package com.onboarding.account.dto.referral;

import java.time.Instant;
import java.util.UUID;

public record ReferralAssignmentResponse(
    UUID id, UUID analystId, String analystDisplayName, Instant assignedAt, Instant unassignedAt,
    String assignedBy, String assignmentReason) {}
