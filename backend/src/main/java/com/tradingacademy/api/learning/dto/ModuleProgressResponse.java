package com.tradingacademy.api.learning.dto;

import java.util.List;
import java.util.UUID;

public record ModuleProgressResponse(
        UUID moduleId,
        String title,
        int position,
        List<VideoProgressResponse> videos
) {
}