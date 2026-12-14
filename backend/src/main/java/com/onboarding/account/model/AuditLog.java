package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Append-only audit row. {@code detail_redacted} never holds personal data or secrets. */
@Entity
@Table(name = "audit_log")
public class AuditLog {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_type", length = 10, nullable = false)
  private ActorType actorType;

  @Column(name = "actor_id", length = 64)
  private String actorId;

  @Column(name = "action", length = 60, nullable = false)
  private String action;

  @Enumerated(EnumType.STRING)
  @Column(name = "severity", length = 8, nullable = false)
  private AuditSeverity severity;

  @Column(name = "entity_type", length = 40)
  private String entityType;

  @Column(name = "entity_id", length = 64)
  private String entityId;

  @Column(name = "correlation_id", length = 64, nullable = false)
  private String correlationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "outcome", length = 10, nullable = false)
  private AuditOutcome outcome;

  @Column(name = "detail_redacted", length = 500)
  private String detailRedacted;

  protected AuditLog() {
    // JPA
  }

  public AuditLog(Instant occurredAt, ActorType actorType, String actorId, String action, AuditSeverity severity,
      String entityType, String entityId, String correlationId, AuditOutcome outcome, String detailRedacted) {
    this.occurredAt = occurredAt;
    this.actorType = actorType;
    this.actorId = actorId;
    this.action = action;
    this.severity = severity;
    this.entityType = entityType;
    this.entityId = entityId;
    this.correlationId = correlationId;
    this.outcome = outcome;
    this.detailRedacted = detailRedacted;
  }

  public Long getId() { return id; }
  public Instant getOccurredAt() { return occurredAt; }
  public ActorType getActorType() { return actorType; }
  public String getActorId() { return actorId; }
  public String getAction() { return action; }
  public AuditSeverity getSeverity() { return severity; }
  public String getEntityType() { return entityType; }
  public String getEntityId() { return entityId; }
  public String getCorrelationId() { return correlationId; }
  public AuditOutcome getOutcome() { return outcome; }
  public String getDetailRedacted() { return detailRedacted; }
}
