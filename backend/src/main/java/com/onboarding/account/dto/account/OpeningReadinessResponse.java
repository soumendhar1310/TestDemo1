package com.onboarding.account.dto.account;

import com.onboarding.account.model.LifecycleState;
import java.util.List;
import java.util.UUID;

public record OpeningReadinessResponse(
    UUID applicationId, LifecycleState lifecycleState, List<GateResultResponse> gates, boolean openingAllowed) {}
