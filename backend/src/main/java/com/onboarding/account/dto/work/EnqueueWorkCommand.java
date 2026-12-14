package com.onboarding.account.dto.work;

import com.onboarding.account.model.WorkType;
import java.util.UUID;

public record EnqueueWorkCommand(
    WorkType workType, UUID applicationId, UUID referralCaseId, Long applicationEventId, String idempotencyKey,
    String payloadReference) {}
