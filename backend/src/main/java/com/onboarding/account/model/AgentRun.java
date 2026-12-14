package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Advisory agent run: inputs, cited source and run time. */
@Entity
@Table(name = "agent_run")
public class AgentRun extends BaseEntity {

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "agent_type", length = 20, nullable = false)
  private AgentType agentType;

  @Enumerated(EnumType.STRING)
  @Column(name = "run_status", length = 10, nullable = false)
  private AgentRunStatus runStatus;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  @Column(name = "input_reference", length = 300, nullable = false)
  private String inputReference;

  @Column(name = "output_reference", length = 300)
  private String outputReference;

  @Column(name = "cited_source", length = 300)
  private String citedSource;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected AgentRun() {
    // JPA
  }

  public AgentRun(UUID id, UUID applicationId, AgentType agentType, AgentRunStatus runStatus, Instant startedAt, Instant completedAt, String inputReference, String outputReference, String citedSource, String correlationId) {
    super(id);
    this.applicationId = applicationId;
    this.agentType = agentType;
    this.runStatus = runStatus;
    this.startedAt = startedAt;
    this.completedAt = completedAt;
    this.inputReference = inputReference;
    this.outputReference = outputReference;
    this.citedSource = citedSource;
    this.correlationId = correlationId;
  }


  public UUID getApplicationId() { return applicationId; }
  public AgentType getAgentType() { return agentType; }
  public AgentRunStatus getRunStatus() { return runStatus; }
  public Instant getStartedAt() { return startedAt; }
  public Instant getCompletedAt() { return completedAt; }
  public String getInputReference() { return inputReference; }
  public String getOutputReference() { return outputReference; }
  public String getCitedSource() { return citedSource; }
  public String getCorrelationId() { return correlationId; }
}
