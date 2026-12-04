package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.entity.FormationModule;

import java.time.Instant;
import java.util.UUID;

public record ModuleResponse(

        UUID id,
        UUID formationId,
        String title,
        String description,
        int position,
        Instant createdAt,
        Instant updatedAt

) {

    public static ModuleResponse from(FormationModule module) {
        return new ModuleResponse(
                module.getId(),
                module.getFormation().getId(),
                module.getTitle(),
                module.getDescription(),
                module.getPosition(),
                module.getCreatedAt(),
                module.getUpdatedAt()
        );
    }
}