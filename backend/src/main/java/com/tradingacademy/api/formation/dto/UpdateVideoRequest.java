package com.tradingacademy.api.formation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record UpdateVideoRequest(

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
        String associatedText

) {
}