package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A versioned rule set held by the rules engine. Only the label and traceability are kept here. */
@Entity
@Table(name = "ruleset_version")
public class RulesetVersion extends BaseEntity {

  @Enumerated(EnumType.STRING)
  @Column(name = "rule_domain", length = 16, nullable = false)
  private RuleDomain ruleDomain;

  @Column(name = "version_label", length = 40, nullable = false)
  private String versionLabel;

  @Column(name = "effective_from", nullable = false)
  private Instant effectiveFrom;

  @Column(name = "effective_to")
  private Instant effectiveTo;

  @Column(name = "traceability_reference", length = 200)
  private String traceabilityReference;

  @Column(name = "is_active", nullable = false)
  private boolean active;

  protected RulesetVersion() {
    // JPA
  }

  public RulesetVersion(UUID id, RuleDomain ruleDomain, String versionLabel, Instant effectiveFrom,
      String traceabilityReference, boolean active) {
    super(id);
    this.ruleDomain = ruleDomain;
    this.versionLabel = versionLabel;
    this.effectiveFrom = effectiveFrom;
    this.traceabilityReference = traceabilityReference;
    this.active = active;
  }

  public RuleDomain getRuleDomain() { return ruleDomain; }
  public String getVersionLabel() { return versionLabel; }
  public Instant getEffectiveFrom() { return effectiveFrom; }
  public Instant getEffectiveTo() { return effectiveTo; }
  public String getTraceabilityReference() { return traceabilityReference; }
  public boolean isActive() { return active; }
}
