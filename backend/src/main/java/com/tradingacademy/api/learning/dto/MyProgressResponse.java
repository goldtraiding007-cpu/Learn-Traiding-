package com.tradingacademy.api.learning.dto;

import java.time.Instant;
import java.util.List;

public record MyProgressResponse(
        Instant evaluatedAt,
        List<FormationProgressResponse> formations
) {
}