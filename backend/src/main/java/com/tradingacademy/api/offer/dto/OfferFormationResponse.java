package com.tradingacademy.api.offer.dto;

import com.tradingacademy.api.formation.enums.FormationLevel;
import com.tradingacademy.api.formation.enums.FormationStatus;
import com.tradingacademy.api.offer.entity.CommercialOfferFormation;

import java.util.UUID;

public record OfferFormationResponse(

        UUID formationId,
        String title,
        FormationLevel level,
        FormationStatus status,
        int accessDurationMonths

) {

    public static OfferFormationResponse from(
            CommercialOfferFormation link
    ) {
        return new OfferFormationResponse(
                link.getFormation().getId(),
                link.getFormation().getTitle(),
                link.getFormation().getLevel(),
                link.getFormation().getStatus(),
                link.getAccessDurationMonths()
        );
    }
}