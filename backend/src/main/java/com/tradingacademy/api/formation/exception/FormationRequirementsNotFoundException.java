package com.tradingacademy.api.formation.exception;

public class FormationRequirementsNotFoundException
        extends RuntimeException {

    public FormationRequirementsNotFoundException(String message) {
        super(message);
    }
}