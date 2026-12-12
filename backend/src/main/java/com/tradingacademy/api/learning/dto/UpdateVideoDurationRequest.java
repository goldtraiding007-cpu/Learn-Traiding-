package com.tradingacademy.api.learning.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateVideoDurationRequest(

        @NotNull
        @DecimalMin(value = "0", inclusive = false)
        @DecimalMax("604800")
        @Digits(integer = 6, fraction = 3)
        BigDecimal durationSeconds

) {
}