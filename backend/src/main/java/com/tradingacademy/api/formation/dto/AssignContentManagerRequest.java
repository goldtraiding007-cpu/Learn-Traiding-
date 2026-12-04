package com.tradingacademy.api.formation.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignContentManagerRequest(

        @NotNull(message = "Le Content Manager est obligatoire")
        UUID userId

) {
}