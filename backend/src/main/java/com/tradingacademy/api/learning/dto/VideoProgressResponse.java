package com.tradingacademy.api.learning.dto;

import com.tradingacademy.api.learning.enums.VideoProgressStatus;

import java.time.Instant;
import java.util.UUID;

public record VideoProgressResponse(
        UUID videoId,
        String title,
        int position,

        Double durationSeconds,
        double maxPositionSeconds,

        Double progressPercentage,
        boolean durationConfigured,

        VideoProgressStatus status,

        Instant startedAt,
        Instant lastWatchedAt,
        Instant completedAt
) {
}