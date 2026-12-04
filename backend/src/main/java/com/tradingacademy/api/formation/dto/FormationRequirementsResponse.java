package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.enums.FormationLevel;

import java.util.List;
import java.util.UUID;

public record FormationRequirementsResponse(

        UUID formationId,
        FormationLevel level,
        List<PrerequisiteOptionResponse> prerequisites

) {
}