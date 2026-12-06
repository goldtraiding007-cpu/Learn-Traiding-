package com.tradingacademy.api.offerassignment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignmentFormationRequest(

        @NotNull(message = "La formation est obligatoire.")
        UUID formationId,

        @NotNull(message = "La durée est obligatoire.")
        @Min(
                value = 1,
                message = "La durée minimale est de 1 mois."
        )
        @Max(
                value = 120,
                message = "La durée maximale est de 120 mois."
        )
        Integer accessDurationMonths

) {
}