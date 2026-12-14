package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.account.RequestAccountOpeningRequest;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.GateFailedException;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.repository.WorkItemRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.service.AuditService;
import com.onboarding.account.service.GateEvaluator;
import com.onboarding.account.service.IdempotencyService;
import com.onboarding.account.service.LifecycleGateService;
import com.onboarding.account.service.OpeningService;
import com.onboarding.account.service.WorkItemService;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OpeningServiceTest {

  private final UUID applicantId = UUID.randomUUID();
  private final CurrentUser user = new CurrentUser(applicantId, UUID.randomUUID(), "a", "APPLICANT", applicantId,
      Set.of("APPLICANT"));
  private Application application;
  private LifecycleGateService gates;
  private WorkItemService workItems;
  private OpeningService service;

  @BeforeEach
  void setUp() {
    application = Application.start(UUID.randomUUID(), "APP-1", applicantId, UUID.randomUUID(), Instant.now(), "t");
    application.applyState(LifecycleState.DETAILS_CAPTURED, Instant.now(), "t");
    ApplicationAccess access = mock(ApplicationAccess.class);
    when(access.owned(any(), any())).thenReturn(application);
    IdempotencyService idempotency = mock(IdempotencyService.class);
    when(idempotency.begin(any(), any(), any(), any(), any())).thenReturn(IdempotencyOutcome.proceed());
    gates = mock(LifecycleGateService.class);
    workItems = mock(WorkItemService.class);
    service = new OpeningService(access, gates, mock(GateEvaluator.class), workItems, mock(WorkItemRepository.class),
        idempotency, mock(AuditService.class));
  }

  @Test
  void anApplicationThatIsNotApprovedCannotOpen() {
    assertThatThrownBy(() -> service.requestOpening(application.getId(), user, "key-12345678",
        new RequestAccountOpeningRequest(0L))).isInstanceOfSatisfying(ApiException.class,
            e -> assertThat(e.getCode()).isEqualTo("INVALID_STATE_TRANSITION"));
    verify(workItems, never()).enqueue(any());
  }

  @Test
  void aFailingGateCreatesNoWorkItem() {
    application.applyState(LifecycleState.IDENTITY_PENDING, Instant.now(), "t");
    application.applyState(LifecycleState.SCREENING, Instant.now(), "t");
    application.applyState(LifecycleState.APPROVED, Instant.now(), "t");
    doThrow(new GateFailedException("GATE_NOT_PASSED", "no", List.of("CURRENT_TERMS_ACCEPTED"))).when(gates)
        .assertOpeningAllowed(application.getId());
    assertThatThrownBy(() -> service.requestOpening(application.getId(), user, "key-12345678",
        new RequestAccountOpeningRequest(application.getVersion() == null ? 0L : application.getVersion())))
        .isInstanceOf(GateFailedException.class);
    verify(workItems, never()).enqueue(any());
  }
}
