package com.onboarding.account.dto.common;

import java.util.List;

/** Standard list envelope: {items, page, pageSize, totalCount}. */
public record PageResponse<T>(List<T> items, int page, int pageSize, long totalCount) {}
