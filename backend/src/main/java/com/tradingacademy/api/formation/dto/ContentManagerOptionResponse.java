package com.tradingacademy.api.formation.dto;

import com.tradingacademy.api.user.entity.UserAccount;

import java.util.UUID;

public record ContentManagerOptionResponse(
        UUID id,
        String firstName,
        String lastName,
        String email
) {

    public static ContentManagerOptionResponse from(
            UserAccount user
    ) {
        return new ContentManagerOptionResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail()
        );
    }
}