package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.enums.FormationLevel;
import com.tradingacademy.api.formation.enums.FormationStatus;

import java.util.UUID;

public record PrerequisiteOptionResponse(

        UUID id,
        String title,
        FormationLevel level,
        FormationStatus status

) {

    public static PrerequisiteOptionResponse from(Formation formation) {
        return new PrerequisiteOptionResponse(
                formation.getId(),
                formation.getTitle(),
                formation.getLevel(),
                formation.getStatus()
        );
    }
}