package com.tradingacademy.api.offerassignment.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record AssignOfferRequest(

        @NotNull(message = "L'offre est obligatoire.")
        UUID offerId,

        @NotEmpty(message = "Les formations de l'offre sont obligatoires.")
        List<
                @NotNull(message = "Une formation est invalide.")
                @Valid AssignmentFormationRequest
                > formations

) {
}