package com.tradingacademy.api.passwordreset.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(

        @NotBlank(message = "Le jeton est obligatoire")
        @Pattern(
                regexp = "[A-Za-z0-9_-]{43}",
                message = "Le format du jeton est invalide"
        )
        String token,

        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(
                min = 12,
                max = 72,
                message = "Le mot de passe doit contenir entre 12 et 72 caractères"
        )
        String password,

        @NotBlank(message = "La confirmation est obligatoire")
        @Size(max = 72)
        String confirmPassword

) {
    @Override
    public String toString() {
        return "ResetPasswordRequest[contenu masqué]";
    }
}