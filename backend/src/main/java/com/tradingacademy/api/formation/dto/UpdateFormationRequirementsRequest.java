package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.enums.FormationLevel;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record UpdateFormationRequirementsRequest(

        @NotNull(message = "Le niveau est obligatoire.")
        FormationLevel level,

        @NotNull(message = "La liste des prérequis est obligatoire.")
        List<
                @NotNull(message = "Un identifiant de prérequis est obligatoire.")
                        UUID
                > prerequisiteIds

) {
}