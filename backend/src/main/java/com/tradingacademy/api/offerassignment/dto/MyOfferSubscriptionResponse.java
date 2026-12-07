package com.tradingacademy.api.offerassignment.dto;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignment;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record MyOfferSubscriptionResponse(

        UUID id,
        String offerName,
        String offerDescription,
        BigDecimal price,
        String currency,
        boolean coachingIncluded,
        int coachingSessions,
        String coachingDescription,
        Instant assignedAt,
        Instant activatedAt,
        OfferAssignmentStatus status,
        List<MyFormationAccessResponse> formations

) {

    public static MyOfferSubscriptionResponse from(
            ClientOfferAssignment assignment,
            Instant evaluatedAt
    ) {
        List<MyFormationAccessResponse> formations =
                assignment.getFormations().stream()
                        .map(formation ->
                                MyFormationAccessResponse.from(
                                        formation,
                                        evaluatedAt
                                )
                        )
                        .sorted(
                                Comparator.comparing(
                                        MyFormationAccessResponse::title,
                                        String.CASE_INSENSITIVE_ORDER
                                ).thenComparing(
                                        formation ->
                                                formation.formationId()
                                                        .toString()
                                )
                        )
                        .toList();

        return new MyOfferSubscriptionResponse(
                assignment.getId(),
                assignment.getOfferName(),
                assignment.getOfferDescription(),
                assignment.getPrice(),
                assignment.getCurrency(),
                assignment.isCoachingIncluded(),
                assignment.getCoachingSessions(),
                assignment.getCoachingDescription(),
                assignment.getAssignedAt(),
                assignment.getActivatedAt(),
                assignment.statusAt(evaluatedAt),
                formations
        );
    }
}