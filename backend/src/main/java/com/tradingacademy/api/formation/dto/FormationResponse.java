package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.enums.FormationLevel;
import com.tradingacademy.api.formation.enums.FormationStatus;

import java.time.Instant;
import java.util.UUID;

public record FormationResponse(
        UUID id,
        String title,
        String description,
        FormationStatus status,
        FormationLevel level,
        UUID createdById,
        Instant createdAt,
        Instant updatedAt,
        Instant publishedAt,
        Instant archivedAt
) {

    public static FormationResponse from(Formation formation) {
        return new FormationResponse(
                formation.getId(),
                formation.getTitle(),
                formation.getDescription(),
                formation.getStatus(),
                formation.getLevel(),
                formation.getCreatedBy().getId(),
                formation.getCreatedAt(),
                formation.getUpdatedAt(),
                formation.getPublishedAt(),
                formation.getArchivedAt()
        );
    }
}