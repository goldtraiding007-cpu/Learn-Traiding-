package com.tradingacademy.api.passwordreset.exception;

public class InvalidPasswordResetTokenException
        extends RuntimeException {

    public InvalidPasswordResetTokenException() {
        super("Lien de réinitialisation invalide, expiré ou déjà utilisé.");
    }
}