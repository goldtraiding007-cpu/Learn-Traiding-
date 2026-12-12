package com.tradingacademy.api.learning.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FormationProgressResponse(
        UUID formationId,
        String formationTitle,

        int totalVideos,
        int completedVideos,

        double progressPercentage,

        boolean started,
        boolean completed,

        Instant completedAt,
        Instant evaluatedAt,

        List<ModuleProgressResponse> modules
) {
}