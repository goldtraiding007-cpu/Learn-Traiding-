package com.tradingacademy.api.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

        @NotBlank(message = "L'e-mail est obligatoire")
        @Email(message = "L'e-mail est invalide")
        @Size(max = 254)
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(max = 72)
        String password

) {
    @Override
    public String toString() {
        return "LoginRequest[contenu masqué]";
    }
}