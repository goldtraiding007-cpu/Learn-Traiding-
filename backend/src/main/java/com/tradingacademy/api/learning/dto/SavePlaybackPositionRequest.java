package com.tradingacademy.api.learning.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record SavePlaybackPositionRequest(

        @NotNull(message = "La position est obligatoire.")
        @DecimalMin(
                value = "0",
                message = "La position ne peut pas être négative."
        )
        @DecimalMax(
                value = "604800",
                message = "La position dépasse la limite autorisée."
        )
        Double positionSeconds,

        @PositiveOrZero(message = "La version ne peut pas être négative.")
        Long version

) {
}