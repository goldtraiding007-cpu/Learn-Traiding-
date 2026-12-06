package com.tradingacademy.api.formation.exception;

public class FormationRequirementsOperationNotAllowedException
        extends RuntimeException {

    public FormationRequirementsOperationNotAllowedException(
            String message
    ) {
        super(message);
    }
}