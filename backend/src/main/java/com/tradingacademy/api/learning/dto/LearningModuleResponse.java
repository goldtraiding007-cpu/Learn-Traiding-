package com.tradingacademy.api.learning.dto;

import java.util.List;
import java.util.UUID;

public record LearningModuleResponse(

        UUID id,
        String title,
        String description,
        int position,
        List<LearningVideoSummaryResponse> videos

) {
}