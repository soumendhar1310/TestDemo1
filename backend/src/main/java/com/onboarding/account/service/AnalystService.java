package com.onboarding.account.service;

import com.onboarding.account.dto.people.AnalystResponse;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.model.AnalystRoleAssignment;
import com.onboarding.account.model.OnboardingAnalyst;
import com.onboarding.account.model.OnboardingRole;
import com.onboarding.account.repository.AnalystRoleAssignmentRepository;
import com.onboarding.account.repository.OnboardingAnalystRepository;
import com.onboarding.account.repository.OnboardingRoleRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AnalystService {

  private final OnboardingAnalystRepository analysts;
  private final OnboardingRoleRepository roles;
  private final AnalystRoleAssignmentRepository assignments;
  private final Clock clock;

  public AnalystService(OnboardingAnalystRepository analysts, OnboardingRoleRepository roles,
      AnalystRoleAssignmentRepository assignments, Clock clock) {
    this.analysts = analysts;
    this.roles = roles;
    this.assignments = assignments;
    this.clock = clock;
  }

  public AnalystResponse get(UUID id) {
    OnboardingAnalyst a = analysts.findById(id).orElseThrow(() -> new NotFoundException("Analyst not found"));
    List<String> names = assignments.findActive(id, Instant.now(clock)).stream()
        .map(AnalystRoleAssignment::getRoleName).sorted().toList();
    return new AnalystResponse(a.getId(), a.getDisplayName(), a.isActive(), names);
  }

  public Optional<UUID> findIdByStaffReference(String staffReference) {
    return analysts.findByStaffSubjectReference(staffReference).map(OnboardingAnalyst::getId);
  }

  @Transactional
  public void ensureRole(String roleName, String description) {
    if (!roles.existsById(roleName)) {
      roles.save(new OnboardingRole(roleName, description));
    }
  }

  @Transactional
  public UUID ensureAnalyst(String staffReference, String displayName) {
    return analysts.findByStaffSubjectReference(staffReference)
        .orElseGet(() -> analysts.save(new OnboardingAnalyst(UUID.randomUUID(), staffReference, displayName, true)))
        .getId();
  }

  @Transactional
  public void ensureAssignment(UUID analystId, String roleName, Instant effectiveFrom) {
    if (!assignments.existsByAnalystIdAndRoleName(analystId, roleName)) {
      assignments.save(new AnalystRoleAssignment(UUID.randomUUID(), analystId, roleName, effectiveFrom, null));
    }
  }
}
