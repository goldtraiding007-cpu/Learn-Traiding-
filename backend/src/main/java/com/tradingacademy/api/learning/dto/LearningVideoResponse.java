package com.tradingacademy.api.learning.dto;

import java.time.Instant;
import java.util.UUID;

public record LearningVideoResponse(

        UUID id,
        UUID formationId,
        UUID moduleId,
        String title,
        int position,
        String videoUrl,
        String associatedText,
        Instant accessEvaluatedAt,
        Instant accessExpiresAt

) {
}