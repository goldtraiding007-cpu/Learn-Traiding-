package com.tradingacademy.api.access.dto;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.enums.FormationLevel;

import java.util.UUID;

public record MissingPrerequisiteResponse(

        UUID id,
        String title,
        FormationLevel level

) {

    public static MissingPrerequisiteResponse from(
            Formation formation
    ) {
        return new MissingPrerequisiteResponse(
                formation.getId(),
                formation.getTitle(),
                formation.getLevel()
        );
    }
}