package com.tradingacademy.api.offer.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record OfferFormationRequest(

        @NotNull(message = "L'identifiant de la formation est obligatoire.")
        UUID formationId,

        @NotNull(message = "La durée d'accès est obligatoire.")
        @Min(
                value = 1,
                message = "La durée d'accès doit être d'au moins 1 mois."
        )
        @Max(
                value = 120,
                message = "La durée d'accès ne doit pas dépasser 120 mois."
        )
        Integer accessDurationMonths

) {
}