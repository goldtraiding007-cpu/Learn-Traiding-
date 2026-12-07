package com.tradingacademy.api.offerassignment.dto;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignmentFormation;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.offerassignment.policy.SubscriptionTrackingPolicy;

import java.time.Instant;
import java.util.UUID;

public record MyFormationAccessResponse(

        UUID id,
        UUID formationId,
        String title,
        int accessDurationMonths,
        Instant startsAt,
        Instant expiresAt,
        OfferAssignmentStatus status,
        boolean expiresSoon

) {

    public static MyFormationAccessResponse from(
            ClientOfferAssignmentFormation formation,
            Instant evaluatedAt
    ) {
        return new MyFormationAccessResponse(
                formation.getId(),
                formation.getFormation().getId(),
                formation.getFormationTitle(),
                formation.getAccessDurationMonths(),
                formation.getStartsAt(),
                formation.getExpiresAt(),
                formation.statusAt(evaluatedAt),
                formation.expiresSoonAt(
                        evaluatedAt,
                        SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS
                )
        );
    }
}