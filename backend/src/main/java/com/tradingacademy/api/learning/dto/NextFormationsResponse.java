package com.tradingacademy.api.learning.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record NextFormationsResponse(
        UUID formationId,
        boolean completed,
        Instant completedAt,
        Instant evaluatedAt,
        List<NextFormationResponse> nextFormations
) {
}