package com.onboarding.account.dto.application;

import com.onboarding.account.model.LifecycleState;
import java.util.List;

/** Parsed list query: optional state filter, optional batch ids, zero-based page and size. */
public record ApplicationPageRequest(LifecycleState lifecycleState, List<java.util.UUID> ids, Integer page,
    Integer size) {}
