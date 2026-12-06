package com.tradingacademy.api.offer.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OfferResponse(

        UUID id,
        String name,
        String description,
        BigDecimal price,
        String currency,
        boolean coachingIncluded,
        int coachingSessions,
        String coachingDescription,
        List<OfferFormationResponse> formations,
        Instant createdAt,
        Instant updatedAt

) {
}