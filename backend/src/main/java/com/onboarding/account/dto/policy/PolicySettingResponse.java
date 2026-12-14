package com.onboarding.account.dto.policy;

public record PolicySettingResponse(
    String policyKey, String valueType, String valueText, String approvalStatus, String description,
    String owningRequirement) {}
