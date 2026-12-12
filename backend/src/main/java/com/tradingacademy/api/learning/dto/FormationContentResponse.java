package com.tradingacademy.api.learning.dto;

import com.tradingacademy.api.formation.enums.FormationLevel;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FormationContentResponse(

        UUID id,
        String title,
        String description,
        FormationLevel level,
        Instant accessEvaluatedAt,
        Instant accessExpiresAt,
        List<LearningModuleResponse> modules

) {
}