package com.tradingacademy.api.exception;

public class FormationRequirementsOperationNotAllowedException
        extends RuntimeException {

    public FormationRequirementsOperationNotAllowedException(
            String message
    ) {
        super(message);
    }
}