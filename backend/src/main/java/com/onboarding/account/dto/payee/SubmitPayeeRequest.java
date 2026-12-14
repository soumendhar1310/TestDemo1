package com.onboarding.account.dto.payee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitPayeeRequest(
    @NotBlank @Size(max = 140) String payeeName, @NotBlank @Size(min = 6, max = 34) String accountValue) {}
