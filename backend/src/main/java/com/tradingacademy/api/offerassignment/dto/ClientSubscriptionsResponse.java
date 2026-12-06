package com.tradingacademy.api.offerassignment.dto;

import com.tradingacademy.api.user.dto.UserResponse;

import java.time.Instant;
import java.util.List;

public record ClientSubscriptionsResponse(

        UserResponse client,
        Instant evaluatedAt,
        int expiringSoonThresholdDays,
        SubscriptionSummaryResponse summary,
        List<OfferAssignmentResponse> assignments

) {
}