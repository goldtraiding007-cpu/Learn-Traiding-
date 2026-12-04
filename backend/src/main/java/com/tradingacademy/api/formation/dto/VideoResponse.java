package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.entity.ModuleVideo;

import java.time.Instant;
import java.util.UUID;

public record VideoResponse(

        UUID id,
        UUID moduleId,
        String title,
        String videoUrl,
        String associatedText,
        int position,
        Instant createdAt,
        Instant updatedAt

) {

    public static VideoResponse from(ModuleVideo video) {
        return new VideoResponse(
                video.getId(),
                video.getModule().getId(),
                video.getTitle(),
                video.getVideoUrl(),
                video.getAssociatedText(),
                video.getPosition(),
                video.getCreatedAt(),
                video.getUpdatedAt()
        );
    }
}