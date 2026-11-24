package com.tradingacademy.api.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException() {
        super("Le compte demandé n'existe pas.");
    }
}