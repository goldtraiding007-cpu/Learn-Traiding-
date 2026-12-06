package com.tradingacademy.api.user.exception;

public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException(String message) {
        super("L'adresse e-mail " + message + " est déjà utilisée.");
    }
}