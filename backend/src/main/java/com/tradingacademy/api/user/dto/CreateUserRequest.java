package com.tradingacademy.api.user.dto;

import com.tradingacademy.api.user.enums.Role;
import com.tradingacademy.api.offerassignment.dto.AssignOfferRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(

        @NotBlank(message = "Le prénom est obligatoire.")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères.")
        String firstName,

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères.")
        String lastName,

        @NotBlank(message = "L'email est obligatoire.")
        @Email(message = "L'email est invalide.")
        @Size(max = 254, message = "L'email ne doit pas dépasser 254 caractères.")
        String email,

        @NotNull(message = "Le rôle est obligatoire.")
        Role role,

        @Valid
        AssignOfferRequest offerAssignment

) {
}