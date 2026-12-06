package com.tradingacademy.api.offerassignment.dto;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignment;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public record OfferAssignmentResponse(

        UUID id,
        UUID clientId,
        UUID sourceOfferId,
        String offerName,
        String offerDescription,
        BigDecimal price,
        String currency,
        boolean coachingIncluded,
        int coachingSessions,
        String coachingDescription,
        UUID assignedById,
        Instant assignedAt,
        Instant activatedAt,
        OfferAssignmentStatus status,
        List<AssignmentFormationResponse> formations

) {

    public static OfferAssignmentResponse from(
            ClientOfferAssignment assignment,
            Instant now
    ) {
        List<AssignmentFormationResponse> formations =
                assignment.getFormations().stream()
                        .map(item ->
                                AssignmentFormationResponse.from(item, now)
                        )
                        .sorted(
                                Comparator.comparing(
                                        AssignmentFormationResponse::title,
                                        String.CASE_INSENSITIVE_ORDER
                                ).thenComparing(
                                        item -> item.formationId().toString()
                                )
                        )
                        .toList();

        return new OfferAssignmentResponse(
                assignment.getId(),
                assignment.getClient().getId(),
                assignment.getSourceOffer().getId(),
                assignment.getOfferName(),
                assignment.getOfferDescription(),
                assignment.getPrice(),
                assignment.getCurrency(),
                assignment.isCoachingIncluded(),
                assignment.getCoachingSessions(),
                assignment.getCoachingDescription(),
                assignment.getAssignedBy().getId(),
                assignment.getAssignedAt(),
                assignment.getActivatedAt(),
                assignment.statusAt(now),
                formations
        );
    }
}