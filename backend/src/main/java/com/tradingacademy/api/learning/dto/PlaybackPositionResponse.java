package com.tradingacademy.api.learning.dto;

import com.tradingacademy.api.learning.entity.VideoPlaybackPosition;

import java.time.Instant;
import java.util.UUID;

public record PlaybackPositionResponse(

        UUID formationId,
        UUID moduleId,
        UUID videoId,
        double positionSeconds,
        Long version,
        Instant updatedAt,
        boolean saved

) {

    public static PlaybackPositionResponse empty(
            UUID formationId,
            UUID moduleId,
            UUID videoId
    ) {
        return new PlaybackPositionResponse(
                formationId,
                moduleId,
                videoId,
                0,
                null,
                null,
                false
        );
    }

    public static PlaybackPositionResponse from(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            VideoPlaybackPosition position
    ) {
        return new PlaybackPositionResponse(
                formationId,
                moduleId,
                videoId,
                position.getPositionSeconds().doubleValue(),
                position.getVersion(),
                position.getUpdatedAt(),
                true
        );
    }
}