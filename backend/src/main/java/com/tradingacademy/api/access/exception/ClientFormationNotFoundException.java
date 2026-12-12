package com.tradingacademy.api.access.exception;

public class ClientFormationNotFoundException extends RuntimeException {

    public ClientFormationNotFoundException() {
        super("Formation introuvable.");
    }
}