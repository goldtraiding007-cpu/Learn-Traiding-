package com.tradingacademy.api.access.dto;

import com.tradingacademy.api.formation.enums.FormationLevel;

import java.util.UUID;

public record MyFormationResponse(

        UUID id,
        String title,
        String description,
        FormationLevel level,
        FormationAccessResponse access

) {
}