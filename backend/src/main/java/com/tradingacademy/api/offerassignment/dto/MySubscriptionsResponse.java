package com.tradingacademy.api.offerassignment.dto;

import java.time.Instant;
import java.util.List;

public record MySubscriptionsResponse(

        Instant evaluatedAt,
        int expiringSoonThresholdDays,
        SubscriptionSummaryResponse summary,
        List<MyOfferSubscriptionResponse> subscriptions

) {
}