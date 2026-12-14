package com.onboarding.account.dto.status;

import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ProgressState;
import java.time.Instant;
import java.util.UUID;

/**
 * Progress only. It carries no screening match type, no risk rating and no referral trigger. {@code replyBy} is the
 * open case's decision target; {@code checksDelayed} is true while an identity or screening work item is waiting
 * to retry or has failed.
 */
public record ApplicationStatusResponse(
    UUID applicationId, String applicationReference, LifecycleState lifecycleState, String statusLabel,
    ProgressState identityProgress, ProgressState checksProgress, boolean referralOpen, Instant replyBy,
    boolean checksDelayed, Instant lastUpdatedAt) {}
