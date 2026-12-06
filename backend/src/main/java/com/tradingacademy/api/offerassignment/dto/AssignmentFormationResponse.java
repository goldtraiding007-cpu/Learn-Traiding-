package com.tradingacademy.api.offerassignment.dto;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignmentFormation;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.offerassignment.policy.SubscriptionTrackingPolicy;

import java.time.Instant;
import java.util.UUID;

public record AssignmentFormationResponse(

        UUID id,
        UUID formationId,
        String title,
        int accessDurationMonths,
        Instant startsAt,
        Instant expiresAt,

        // Conservé pour le frontend existant d'US12.
        boolean active,

        OfferAssignmentStatus status,
        boolean expiresSoon

) {

    public static AssignmentFormationResponse from(
            ClientOfferAssignmentFormation formation,
            Instant now
    ) {
        OfferAssignmentStatus status = formation.statusAt(now);

        return new AssignmentFormationResponse(
                formation.getId(),
                formation.getFormation().getId(),
                formation.getFormationTitle(),
                formation.getAccessDurationMonths(),
                formation.getStartsAt(),
                formation.getExpiresAt(),
                status == OfferAssignmentStatus.ACTIVE,
                status,
                formation.expiresSoonAt(
                        now,
                        SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS
                )
        );
    }
}