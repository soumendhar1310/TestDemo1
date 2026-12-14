package com.onboarding.account.repository;

import com.onboarding.account.model.PolicySetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PolicySettingRepository extends JpaRepository<PolicySetting, String> {}
