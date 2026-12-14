package com.onboarding.account.dto.application;

import com.onboarding.account.model.SupportNeedCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RecordSupportNeedRequest(@NotNull SupportNeedCategory supportNeedCategory,
    @Size(max = 300) String supportNeedNote, @NotNull Boolean consented) {}
