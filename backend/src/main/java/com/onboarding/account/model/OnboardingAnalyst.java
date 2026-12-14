package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "onboarding_analyst")
public class OnboardingAnalyst extends BaseEntity {

  @Column(name = "staff_subject_reference", length = 120, nullable = false)
  private String staffSubjectReference;

  @Column(name = "display_name", length = 120, nullable = false)
  private String displayName;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  protected OnboardingAnalyst() {
    // JPA
  }

  public OnboardingAnalyst(UUID id, String staffSubjectReference, String displayName, boolean active) {
    super(id);
    this.staffSubjectReference = staffSubjectReference;
    this.displayName = displayName;
    this.active = active;
  }

  public String getStaffSubjectReference() { return staffSubjectReference; }
  public String getDisplayName() { return displayName; }
  public boolean isActive() { return active; }
}
