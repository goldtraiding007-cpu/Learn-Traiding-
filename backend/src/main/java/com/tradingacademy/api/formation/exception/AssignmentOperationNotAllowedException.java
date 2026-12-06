package com.tradingacademy.api.formation.exception;

public class AssignmentOperationNotAllowedException
        extends RuntimeException {

    public AssignmentOperationNotAllowedException(
            String message
    ) {
        super(message);
    }
}