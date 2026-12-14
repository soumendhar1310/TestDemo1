package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ConflictException;
import com.onboarding.account.model.IdempotencyRecord;
import com.onboarding.account.repository.IdempotencyRecordRepository;
import com.onboarding.account.service.IdempotencyService;
import com.onboarding.account.service.PolicyService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

  final Instant now = Instant.parse("2026-01-01T10:00:00Z");
  @Mock IdempotencyRecordRepository repository;
  @Mock PolicyService policies;
  IdempotencyService service;

  @BeforeEach
  void setUp() {
    service = new IdempotencyService(repository, policies, Clock.fixed(now, ZoneOffset.UTC));
  }

  private IdempotencyRecord record(String hash, Instant expires) {
    return new IdempotencyRecord(UUID.randomUUID(), "k1", "op", "p1", hash, null, expires);
  }

  @Test
  void firstUseStoresARecordAndProceeds() {
    when(repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey("op", "p1", "k1"))
        .thenReturn(Optional.empty());
    when(policies.getInt(PolicyService.IDEMPOTENCY_RETENTION_HOURS)).thenReturn(24);
    IdempotencyOutcome outcome = service.begin("op", "p1", "k1", "h1", null);
    assertThat(outcome.replay()).isFalse();
    verify(repository).save(any(IdempotencyRecord.class));
  }

  @Test
  void completedRecordWithSameRequestReplays() {
    IdempotencyRecord existing = record("h1", now.plusSeconds(60));
    existing.complete(201, "application/123");
    when(repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey("op", "p1", "k1"))
        .thenReturn(Optional.of(existing));
    IdempotencyOutcome outcome = service.begin("op", "p1", "k1", "h1", null);
    assertThat(outcome.replay()).isTrue();
    assertThat(outcome.responseStatus()).isEqualTo(201);
    assertThat(outcome.responseReference()).isEqualTo("application/123");
  }

  @Test
  void sameKeyDifferentRequestIsRejected() {
    when(repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey("op", "p1", "k1"))
        .thenReturn(Optional.of(record("h1", now.plusSeconds(60))));
    assertThatThrownBy(() -> service.begin("op", "p1", "k1", "OTHER", null)).isInstanceOf(ApiException.class)
        .extracting("code").isEqualTo(IdempotencyService.KEY_REUSED);
  }

  @Test
  void inProgressRecordIsAConflict() {
    when(repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey("op", "p1", "k1"))
        .thenReturn(Optional.of(record("h1", now.plusSeconds(60))));
    assertThatThrownBy(() -> service.begin("op", "p1", "k1", "h1", null)).isInstanceOf(ConflictException.class);
  }

  @Test
  void expiredRecordIsReplacedAndTheRequestProceeds() {
    IdempotencyRecord old = record("h1", now.minusSeconds(1));
    when(repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey("op", "p1", "k1"))
        .thenReturn(Optional.of(old));
    when(policies.getInt(PolicyService.IDEMPOTENCY_RETENTION_HOURS)).thenReturn(24);
    assertThat(service.begin("op", "p1", "k1", "h2", null).replay()).isFalse();
    verify(repository).delete(old);
  }

  @Test
  void completeStoresTheResponse() {
    IdempotencyRecord existing = record("h1", now.plusSeconds(60));
    when(repository.findByOperationNameAndPrincipalReferenceAndIdempotencyKey("op", "p1", "k1"))
        .thenReturn(Optional.of(existing));
    service.complete("op", "p1", "k1", 200, "ref");
    assertThat(existing.getResponseStatus()).isEqualTo(200);
  }
}
