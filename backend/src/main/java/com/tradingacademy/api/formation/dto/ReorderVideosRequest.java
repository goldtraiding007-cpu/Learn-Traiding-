package com.tradingacademy.api.formation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReorderVideosRequest(

        @NotNull(message = "La liste des vidéos est obligatoire.")
        List<
                @NotNull(message = "Un identifiant de vidéo est obligatoire.")
                        UUID
                > videoIds

) {
}