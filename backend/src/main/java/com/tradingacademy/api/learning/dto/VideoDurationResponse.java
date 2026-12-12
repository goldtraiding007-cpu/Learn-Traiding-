package com.tradingacademy.api.learning.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record VideoDurationResponse(
        UUID videoId,
        BigDecimal durationSeconds
) {
}