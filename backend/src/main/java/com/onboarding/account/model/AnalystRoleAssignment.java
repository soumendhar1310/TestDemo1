package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analyst_role_assignment")
public class AnalystRoleAssignment extends BaseEntity {

  @Column(name = "analyst_id", nullable = false)
  private UUID analystId;

  @Column(name = "role_name", length = 60, nullable = false)
  private String roleName;

  @Column(name = "effective_from", nullable = false)
  private Instant effectiveFrom;

  @Column(name = "effective_to")
  private Instant effectiveTo;

  protected AnalystRoleAssignment() {
    // JPA
  }

  public AnalystRoleAssignment(UUID id, UUID analystId, String roleName, Instant effectiveFrom, Instant effectiveTo) {
    super(id);
    this.analystId = analystId;
    this.roleName = roleName;
    this.effectiveFrom = effectiveFrom;
    this.effectiveTo = effectiveTo;
  }

  public UUID getAnalystId() { return analystId; }
  public String getRoleName() { return roleName; }
  public Instant getEffectiveFrom() { return effectiveFrom; }
  public Instant getEffectiveTo() { return effectiveTo; }
}
