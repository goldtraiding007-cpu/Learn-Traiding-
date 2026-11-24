package com.tradingacademy.api.exception;

public class InvalidPasswordResetTokenException
        extends RuntimeException {

    public InvalidPasswordResetTokenException() {
        super("Lien de réinitialisation invalide, expiré ou déjà utilisé.");
    }
}