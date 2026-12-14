package com.onboarding.account.mapper;

import com.onboarding.account.dto.policy.PolicySettingResponse;
import com.onboarding.account.model.PolicySetting;

public final class PolicySettingMapper {

  private PolicySettingMapper() {}

  public static PolicySettingResponse toResponse(PolicySetting p) {
    return new PolicySettingResponse(p.getPolicyKey(), p.getValueType().name(), p.getValueText(),
        p.getApprovalStatus().name(), p.getDescription(), p.getOwningRequirement());
  }
}
