package com.tradingacademy.api.formation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ReorderModulesRequest(

        @NotNull(message = "La liste des modules est obligatoire.")
        List<
                @NotNull(message = "Un identifiant de module est obligatoire.")
                        UUID
                > moduleIds

) {
}