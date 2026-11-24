package com.tradingacademy.api.formation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateFormationRequest(

        @NotBlank(message = "Le titre est obligatoire")
        @Size(
                max = 200,
                message = "Le titre ne doit pas dépasser 200 caractères"
        )
        String title,

        @NotNull(message = "La description doit être fournie")
        @Size(
                max = 10000,
                message = "La description ne doit pas dépasser 10000 caractères"
        )
        String description

) {
}