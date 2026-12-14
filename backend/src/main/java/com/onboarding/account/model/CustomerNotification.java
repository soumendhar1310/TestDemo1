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
import java.util.UUID;

/** A record that the applicant is to be told something. Nothing is delivered from here. */
@Entity
@Table(name = "customer_notification")
public class CustomerNotification {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  private Long id;

  @Column(name = "application_id", nullable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "channel", length = 12, nullable = false)
  private NotificationChannel channel;

  @Column(name = "notification_type", length = 24, nullable = false)
  private String notificationType;

  @Enumerated(EnumType.STRING)
  @Column(name = "notification_status", length = 10, nullable = false)
  private NotificationStatus notificationStatus;

  @Column(name = "payload_reference", length = 300)
  private String payloadReference;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "delivered_at")
  private Instant deliveredAt;

  @Column(name = "correlation_id", length = 64)
  private String correlationId;

  protected CustomerNotification() {
    // JPA
  }

  public CustomerNotification(UUID applicationId, String notificationType, String payloadReference, Instant at,
      String correlationId) {
    this.applicationId = applicationId;
    this.channel = NotificationChannel.IN_APP;
    this.notificationType = notificationType;
    this.notificationStatus = NotificationStatus.RECORDED;
    this.payloadReference = payloadReference;
    this.createdAt = at;
    this.correlationId = correlationId;
  }

  public Long getId() { return id; }
  public UUID getApplicationId() { return applicationId; }
  public String getNotificationType() { return notificationType; }
  public NotificationStatus getNotificationStatus() { return notificationStatus; }
  public String getPayloadReference() { return payloadReference; }
}
