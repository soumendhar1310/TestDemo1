package com.onboarding.account.dto.auth;

import java.util.List;
import java.util.UUID;

public record PrincipalResponse(
    UUID userId,
    String loginName,
    String principalType,
    String displayName,
    UUID applicantId,
    UUID analystId,
    List<String> roles) {}
