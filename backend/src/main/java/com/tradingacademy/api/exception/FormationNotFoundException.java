package com.tradingacademy.api.exception;

public class FormationNotFoundException extends RuntimeException {

    public FormationNotFoundException() {
        super("La formation demandée n'existe pas.");
    }
}