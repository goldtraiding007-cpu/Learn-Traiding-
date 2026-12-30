package com.tradingacademy.api.learning.dto;

import com.tradingacademy.api.access.dto.FormationAccessResponse;
import com.tradingacademy.api.formation.enums.FormationLevel;

import java.util.UUID;

public record NextFormationResponse(
        UUID formationId,
        String title,
        FormationLevel level,
        FormationAccessResponse access
) {
}