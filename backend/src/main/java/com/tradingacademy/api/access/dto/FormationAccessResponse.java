package com.tradingacademy.api.access.dto;

import com.tradingacademy.api.access.enums.FormationAccessStatus;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FormationAccessResponse(

        UUID formationId,
        Instant evaluatedAt,

        // Validité commerciale des droits regroupés.
        OfferAssignmentStatus rightStatus,

        // Résultat final après publication et prérequis.
        FormationAccessStatus status,

        boolean accessible,
        String reason,
        Instant expiresAt,
        boolean expiresSoon,
        List<MissingPrerequisiteResponse> missingPrerequisites

) {
}