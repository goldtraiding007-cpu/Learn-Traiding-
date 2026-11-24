package com.tradingacademy.api.auth.dto;

import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.Role;

import java.util.UUID;

public record AuthenticatedUserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        Role role
) {

    public static AuthenticatedUserResponse from(UserAccount user) {
        return new AuthenticatedUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole()
        );
    }
}