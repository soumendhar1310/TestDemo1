package com.onboarding.account.model;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import java.util.UUID;

/** Mapped superclass for tables keyed by a UUID generated in Java. */
@MappedSuperclass
public abstract class BaseEntity extends TimestampedEntity {

  @Id
  @Column(name = "id", nullable = false, updatable = false)
  private UUID id;

  protected BaseEntity() {
    // JPA
  }

  protected BaseEntity(UUID id) {
    this.id = Objects.requireNonNull(id, "id");
  }

  public UUID getId() {
    return id;
  }
}
