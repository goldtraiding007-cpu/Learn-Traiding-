package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.formation.entity.ContentAssignment;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record ContentAssignmentResponse(
        UUID id,
        UUID userId,
        String firstName,
        String lastName,
        String email,
        Role role,
        AccountStatus status,
        Instant assignedAt
) {

    public static ContentAssignmentResponse from(
            ContentAssignment assignment
    ) {
        UserAccount user = assignment.getUser();

        return new ContentAssignmentResponse(
                assignment.getId(),
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                assignment.getAssignedAt()
        );
    }
}