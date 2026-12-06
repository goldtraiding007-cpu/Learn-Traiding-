package com.tradingacademy.api.formation.exception;

public class FormationOperationNotAllowedException
        extends RuntimeException {

    public FormationOperationNotAllowedException(String message) {
        super(message);
    }
}