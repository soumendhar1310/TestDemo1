package com.onboarding.account.service;

import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.exception.ValidationException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Page size and batch-id limits read from policy; nothing is defaulted when a limit is not configured. */
@Component
public class PagingService {

  private static final int DEFAULT_PAGE_SIZE = 20;

  private final PolicyService policies;

  public PagingService(PolicyService policies) {
    this.policies = policies;
  }

  public Pageable pageable(Integer page, Integer size, Sort sort) {
    int max = policies.getInt(PolicyService.API_PAGE_MAX_SIZE);
    int p = page == null ? 0 : page;
    int s = size == null ? Math.min(DEFAULT_PAGE_SIZE, max) : size;
    if (p < 0 || s < 1 || s > max) {
      throw new ValidationException("The paging parameters are not valid", List.of(
          new FieldViolation("size", "INVALID", "page must be 0 or more and size between 1 and " + max)));
    }
    return PageRequest.of(p, s, sort);
  }

  /** Distinct ids, at most the batch limit. */
  public List<UUID> batchIds(List<UUID> ids) {
    int max = policies.getInt(PolicyService.API_BATCH_IDS_MAX);
    LinkedHashSet<UUID> distinct = new LinkedHashSet<>(ids);
    if (distinct.size() > max) {
      throw new ValidationException("Too many ids", List.of(
          new FieldViolation("ids", "TOO_MANY", "at most " + max + " ids may be requested")));
    }
    return List.copyOf(distinct);
  }
}
