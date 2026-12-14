package com.onboarding.account.dto.identity;

import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.WorkStatus;
import com.onboarding.account.model.WorkType;
import java.time.Instant;
import java.util.UUID;

/** Receipt for work queued in the outbox in the same transaction as the state change. */
public record WorkItemReceipt(
    UUID workItemId, WorkType workType, WorkStatus workStatus, UUID applicationId, LifecycleState applicationState,
    String correlationId, Instant acceptedAt) {}
