package com.tradingacademy.api.exception;

public class FormationOperationNotAllowedException
        extends RuntimeException {

    public FormationOperationNotAllowedException(String message) {
        super(message);
    }
}