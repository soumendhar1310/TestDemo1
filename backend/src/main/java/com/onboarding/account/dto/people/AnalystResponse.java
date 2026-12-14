package com.onboarding.account.dto.people;

import java.util.List;
import java.util.UUID;

public record AnalystResponse(UUID id, String displayName, boolean active, List<String> roles) {}
