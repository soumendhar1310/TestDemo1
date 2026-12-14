package com.onboarding.account.repository;

import com.onboarding.account.model.WorkItem;
import com.onboarding.account.model.WorkStatus;
import com.onboarding.account.model.WorkType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkItemRepository extends JpaRepository<WorkItem, UUID> {

  Optional<WorkItem> findByWorkTypeAndIdempotencyKey(WorkType workType, String idempotencyKey);

  List<WorkItem> findByApplicationIdOrderByCreatedAtAsc(UUID applicationId);

  @Query("select w from WorkItem w where (w.workStatus in :waiting and w.nextAttemptAt <= :now) "
      + "or (w.workStatus = :claimed and w.claimedAt < :staleBefore and w.attemptCount < w.maxAttempts) "
      + "order by w.nextAttemptAt asc")
  List<WorkItem> findDue(@Param("waiting") List<WorkStatus> waiting, @Param("claimed") WorkStatus claimed,
      @Param("now") Instant now, @Param("staleBefore") Instant staleBefore, Pageable pageable);

  List<WorkItem> findByApplicationIdAndWorkTypeIn(UUID applicationId, java.util.Collection<WorkType> types);
}
