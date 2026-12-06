package com.tradingacademy.api.offer.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record UpdateOfferRequest(

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(
                max = 200,
                message = "Le nom ne doit pas dépasser 200 caractères."
        )
        String name,

        @Size(
                max = 10000,
                message = "La description ne doit pas dépasser 10000 caractères."
        )
        String description,

        @NotNull(message = "Le prix est obligatoire.")
        @DecimalMin(
                value = "0.00",
                message = "Le prix doit être positif ou nul."
        )
        @Digits(
                integer = 10,
                fraction = 2,
                message = "Le prix doit contenir au maximum "
                        + "10 chiffres entiers et 2 décimales."
        )
        BigDecimal price,

        @NotNull(message = "Indiquez si le coaching est inclus.")
        Boolean coachingIncluded,

        @NotNull(message = "Le nombre de séances est obligatoire.")
        @Min(value = 0, message = "Le nombre de séances ne peut pas être négatif.")
        @Max(value = 1000, message = "Le nombre de séances ne peut pas dépasser 1000.")
        Integer coachingSessions,

        @Size(
                max = 10000,
                message = "La description du coaching ne doit pas "
                        + "dépasser 10000 caractères."
        )
        String coachingDescription,

        @NotEmpty(message = "Sélectionnez au moins une formation.")
        List<
                @NotNull(message = "Une formation sélectionnée est invalide.")
                @Valid OfferFormationRequest
                > formations

) {
}