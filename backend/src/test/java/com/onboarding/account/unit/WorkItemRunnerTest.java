package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.work.WorkClaim;
import com.onboarding.account.event.InProcessEventBus;
import com.onboarding.account.model.WorkType;
import com.onboarding.account.service.WorkItemHandler;
import com.onboarding.account.service.WorkItemRunner;
import com.onboarding.account.service.WorkItemService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.OptimisticLockingFailureException;

class WorkItemRunnerTest {

  final WorkItemService service = mock(WorkItemService.class);
  final UUID id = UUID.randomUUID();

  private WorkClaim claim(WorkType type) {
    return new WorkClaim(id, type, UUID.randomUUID(), null, 7L, 1, 5, null, "corr-0001");
  }

  private WorkItemRunner runner(WorkItemHandler... handlers) {
    return new WorkItemRunner(service, List.of(handlers), new InProcessEventBus(), Runnable::run);
  }

  private static WorkItemHandler handler(WorkType type, List<WorkClaim> seen, RuntimeException toThrow) {
    return new WorkItemHandler() {
      @Override public WorkType workType() { return type; }
      @Override public void handle(WorkClaim claim) {
        seen.add(claim);
        if (toThrow != null) {
          throw toThrow;
        }
      }
    };
  }

  @Test
  void dispatchesToTheHandlerForTheWorkTypeAndCompletes() {
    List<WorkClaim> seen = new ArrayList<>();
    List<WorkClaim> other = new ArrayList<>();
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenReturn(Optional.of(claim(WorkType.EVENT_PUBLISH)));

    int processed = runner(handler(WorkType.EVENT_PUBLISH, seen, null), handler(WorkType.CASE_SYNC, other, null))
        .runDueNow();

    assertThat(processed).isEqualTo(1);
    assertThat(seen).hasSize(1);
    assertThat(other).isEmpty();
    verify(service).complete(id);
  }

  @Test
  void aFailingHandlerSchedulesARetry() {
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenReturn(Optional.of(claim(WorkType.EVENT_PUBLISH)));
    runner(handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), new IllegalStateException("boom"))).runDueNow();
    verify(service).failed(id, "IllegalStateException");
    verify(service, never()).complete(any());
  }

  @Test
  void anItemClaimedByAnotherWorkerIsSkipped() {
    List<WorkClaim> seen = new ArrayList<>();
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenThrow(new OptimisticLockingFailureException("claimed elsewhere"));
    assertThat(runner(handler(WorkType.EVENT_PUBLISH, seen, null)).runDueNow()).isZero();
    assertThat(seen).isEmpty();
  }

  @Test
  void aBusyDatabaseOnClaimMeansSomeoneElseHasIt() {
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenThrow(new CannotAcquireLockException("SQLITE_BUSY"));
    assertThat(runner(handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), null)).runDueNow()).isZero();
  }

  @Test
  void aBusyDatabaseWhenCompletingIsRetried() {
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenReturn(Optional.of(claim(WorkType.EVENT_PUBLISH)));
    org.mockito.Mockito.doThrow(new CannotAcquireLockException("SQLITE_BUSY")).doNothing().when(service).complete(id);
    runner(handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), null)).runDueNow();
    org.mockito.Mockito.verify(service, org.mockito.Mockito.times(2)).complete(id);
  }

  @Test
  void aNotDueItemIsSkipped() {
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenReturn(Optional.empty());
    assertThat(runner(handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), null)).runDueNow()).isZero();
  }

  @Test
  void anItemWithoutAHandlerIsFailedNotRetriedForever() {
    when(service.dueIds(20)).thenReturn(List.of(id));
    when(service.claim(eq(id), anyString())).thenReturn(Optional.of(claim(WorkType.ACCOUNT_OPEN)));
    runner(handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), null)).runDueNow();
    verify(service).fail(id, "NO_HANDLER");
  }

  @Test
  void twoHandlersForOneTypeAreRejectedAtStartup() {
    WorkItemHandler a = handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), null);
    WorkItemHandler b = handler(WorkType.EVENT_PUBLISH, new ArrayList<>(), null);
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> runner(a, b))
        .isInstanceOf(IllegalStateException.class);
  }
}
