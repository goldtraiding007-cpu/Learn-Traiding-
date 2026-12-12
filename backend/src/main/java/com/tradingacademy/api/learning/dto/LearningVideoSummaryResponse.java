package com.tradingacademy.api.learning.dto;

import java.util.UUID;

public record LearningVideoSummaryResponse(

        UUID id,
        String title,
        int position

) {
}