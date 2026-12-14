package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "policy_setting")
public class PolicySetting extends TimestampedEntity {

  @Id
  @Column(name = "policy_key", length = 100, nullable = false, updatable = false)
  private String policyKey;

  @Enumerated(EnumType.STRING)
  @Column(name = "value_type", length = 8, nullable = false)
  private PolicyValueType valueType;

  @Column(name = "value_text", length = 500)
  private String valueText;

  @Enumerated(EnumType.STRING)
  @Column(name = "approval_status", length = 20, nullable = false)
  private ApprovalStatus approvalStatus;

  @Column(name = "description", length = 500, nullable = false)
  private String description;

  @Column(name = "owning_requirement", length = 40, nullable = false)
  private String owningRequirement;

  protected PolicySetting() {
    // JPA
  }

  public PolicySetting(String policyKey, PolicyValueType valueType, String valueText,
      ApprovalStatus approvalStatus, String description, String owningRequirement) {
    this.policyKey = policyKey;
    this.valueType = valueType;
    this.valueText = valueText;
    this.approvalStatus = approvalStatus;
    this.description = description;
    this.owningRequirement = owningRequirement;
  }

  /** Records a clearly marked development assumption for a value that is still pending approval. */
  public void assume(String value) {
    this.valueText = value;
    this.approvalStatus = ApprovalStatus.ASSUMPTION;
  }

  public String getPolicyKey() { return policyKey; }
  public PolicyValueType getValueType() { return valueType; }
  public String getValueText() { return valueText; }
  public ApprovalStatus getApprovalStatus() { return approvalStatus; }
  public String getDescription() { return description; }
  public String getOwningRequirement() { return owningRequirement; }
}
