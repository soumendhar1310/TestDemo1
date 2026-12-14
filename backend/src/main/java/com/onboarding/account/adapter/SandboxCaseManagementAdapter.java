package com.onboarding.account.adapter;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Accepts every case in memory and returns a deterministic reference; resolves inside the app. */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxCaseManagementAdapter implements CaseManagementPort {

  private final List<CaseRequest> created = new CopyOnWriteArrayList<>();

  @Override
  public String createCase(CaseRequest request) {
    if (created.stream().noneMatch(c -> c.caseReference().equals(request.caseReference()))) {
      created.add(request);
    }
    return "SBX-CASE-" + request.caseReference();
  }

  public List<CaseRequest> created() {
    return List.copyOf(created);
  }
}
