package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Append-only business event evidence. The application is a plain UUID column (no association). */
@Entity
@Table(name = "application_event")
public class ApplicationEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Convert(converter = EventNameConverter.class)
  @Column(name = "event_name", length = 24, nullable = false)
  private EventName eventName;

  @Column(name = "occurred_at", nullable = false)
  private Instant occurredAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "actor_type", length = 10, nullable = false)
  private ActorType actorType;

  @Column(name = "actor_id", length = 64)
  private String actorId;

  @Column(name = "correlation_id", length = 64, nullable = false)
  private String correlationId;

  @Column(name = "causation_reference", length = 120)
  private String causationReference;

  @Column(name = "input_summary", length = 500)
  private String inputSummary;

  @Column(name = "cited_source", length = 300)
  private String citedSource;

  @Enumerated(EnumType.STRING)
  @Column(name = "agent_type", length = 20)
  private AgentType agentType;

  @Column(name = "agent_run_id")
  private UUID agentRunId;

  @Column(name = "payload_reference", length = 300)
  private String payloadReference;

  protected ApplicationEvent() {
    // JPA
  }

  public ApplicationEvent(UUID applicationId, EventName eventName, Instant occurredAt, ActorType actorType,
      String actorId, String correlationId, String causationReference, String inputSummary, String citedSource,
      AgentType agentType, UUID agentRunId, String payloadReference) {
    this.applicationId = applicationId;
    this.eventName = eventName;
    this.occurredAt = occurredAt;
    this.actorType = actorType;
    this.actorId = actorId;
    this.correlationId = correlationId;
    this.causationReference = causationReference;
    this.inputSummary = inputSummary;
    this.citedSource = citedSource;
    this.agentType = agentType;
    this.agentRunId = agentRunId;
    this.payloadReference = payloadReference;
  }

  public Long getId() { return id; }
  public UUID getApplicationId() { return applicationId; }
  public EventName getEventName() { return eventName; }
  public Instant getOccurredAt() { return occurredAt; }
  public ActorType getActorType() { return actorType; }
  public String getActorId() { return actorId; }
  public String getCorrelationId() { return correlationId; }
  public String getCausationReference() { return causationReference; }
  public String getInputSummary() { return inputSummary; }
  public String getCitedSource() { return citedSource; }
  public AgentType getAgentType() { return agentType; }
  public UUID getAgentRunId() { return agentRunId; }
  public String getPayloadReference() { return payloadReference; }
}
