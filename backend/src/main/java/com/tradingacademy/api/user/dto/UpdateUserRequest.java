package com.tradingacademy.api.user.dto;

import com.tradingacademy.api.user.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(
                max = 100,
                message = "Le prénom ne doit pas dépasser 100 caractères"
        )
        String firstName,

        @NotBlank(message = "Le nom est obligatoire")
        @Size(
                max = 100,
                message = "Le nom ne doit pas dépasser 100 caractères"
        )
        String lastName,

        @NotNull(message = "Le rôle est obligatoire")
        Role role

) {
}