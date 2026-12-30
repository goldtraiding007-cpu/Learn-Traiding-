package com.tradingacademy.api.formation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateVideoRequest(

        @NotBlank(message = "Le titre est obligatoire.")
        @Size(
                max = 200,
                message = "Le titre ne doit pas dépasser 200 caractères."
        )
        String title,

        @NotBlank(message = "L'URL de la vidéo est obligatoire.")
        @Size(
                max = 2048,
                message = "L'URL ne doit pas dépasser 2048 caractères."
        )
        @URL(
                protocol = "https",
                message = "L'URL doit être une adresse HTTPS valide."
        )
        String videoUrl,

        @Size(
                max = 50000,
                message = "Le texte ne doit pas dépasser 50000 caractères."
        )
        String associatedText,

        @NotNull(message = "La durée de la vidéo est obligatoire.")
        @DecimalMin(
                value = "0",
                inclusive = false,
                message = "La durée doit être supérieure à zéro."
        )
        @DecimalMax(
                value = "604800",
                message = "La durée maximale est de 7 jours."
        )
        @Digits(integer = 6, fraction = 3)
                BigDecimal durationSeconds
) {
}