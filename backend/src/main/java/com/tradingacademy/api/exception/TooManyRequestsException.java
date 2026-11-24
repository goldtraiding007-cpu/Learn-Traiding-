package com.tradingacademy.api.exception;

public class TooManyRequestsException extends RuntimeException {

    public TooManyRequestsException() {
        super("Trop de demandes. Réessayez plus tard.");
    }
}