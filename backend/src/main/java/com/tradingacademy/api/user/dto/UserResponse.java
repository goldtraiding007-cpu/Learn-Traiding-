package com.tradingacademy.api.user.dto;

import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(

        UUID id,
        String firstName,
        String lastName,
        String email,
        Role role,
        AccountStatus status,
        Instant firstLoginAt,
        Instant createdAt

) {

    public static UserResponse from(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getFirstLoginAt(),
                user.getCreatedAt()
        );
    }
}