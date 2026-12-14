package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "onboarding_role")
public class OnboardingRole extends TimestampedEntity {

  public static final String ONBOARDING_ANALYST = "ONBOARDING_ANALYST";

  @Id
  @Column(name = "role_name", length = 60, nullable = false, updatable = false)
  private String roleName;

  @Column(name = "description", length = 300, nullable = false)
  private String description;

  protected OnboardingRole() {
    // JPA
  }

  public OnboardingRole(String roleName, String description) {
    this.roleName = roleName;
    this.description = description;
  }

  public String getRoleName() { return roleName; }
  public String getDescription() { return description; }
}
