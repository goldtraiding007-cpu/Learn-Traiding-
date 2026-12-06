package com.tradingacademy.api.offerassignment.dto;

public record SubscriptionSummaryResponse(

        long totalOffers,
        long pendingOffers,
        long activeOffers,
        long expiredOffers,

        long totalFormationAccesses,
        long pendingFormationAccesses,
        long activeFormationAccesses,
        long expiredFormationAccesses,
        long expiringSoonFormationAccesses

) {
}