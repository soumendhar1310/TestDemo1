package com.onboarding.account.dto.decision;

import java.util.UUID;

public record DeclineReasonResponse(
    UUID id, String reasonText, int displayOrder, String reasonCode) {}
