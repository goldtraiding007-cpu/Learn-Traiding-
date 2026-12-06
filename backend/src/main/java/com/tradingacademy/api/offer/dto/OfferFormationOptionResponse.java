package com.tradingacademy.api.offer.dto;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.enums.FormationLevel;
import com.tradingacademy.api.formation.enums.FormationStatus;

import java.util.UUID;

public record OfferFormationOptionResponse(

        UUID id,
        String title,
        FormationLevel level,
        FormationStatus status

) {

    public static OfferFormationOptionResponse from(Formation formation) {
        return new OfferFormationOptionResponse(
                formation.getId(),
                formation.getTitle(),
                formation.getLevel(),
                formation.getStatus()
        );
    }
}