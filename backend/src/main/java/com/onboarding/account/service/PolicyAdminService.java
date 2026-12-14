package com.onboarding.account.service;

import com.onboarding.account.dto.policy.PolicySettingResponse;
import com.onboarding.account.mapper.PolicySettingMapper;
import com.onboarding.account.model.ApprovalStatus;
import com.onboarding.account.model.PolicySetting;
import com.onboarding.account.repository.PolicySettingRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads policy rows and, for the development seeder only, records marked assumptions. */
@Service
public class PolicyAdminService {

  private final PolicySettingRepository repository;

  public PolicyAdminService(PolicySettingRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public List<PolicySettingResponse> listAll() {
    return repository.findAll().stream().map(PolicySettingMapper::toResponse).toList();
  }

  /** Sets an ASSUMPTION value only where the key exists and is still PENDING_APPROVAL. Returns true if written. */
  @Transactional
  public boolean assumeIfPending(String key, String value) {
    return repository.findById(key).filter(p -> p.getApprovalStatus() == ApprovalStatus.PENDING_APPROVAL)
        .map((PolicySetting p) -> {
          p.assume(value);
          return true;
        }).orElse(false);
  }
}
