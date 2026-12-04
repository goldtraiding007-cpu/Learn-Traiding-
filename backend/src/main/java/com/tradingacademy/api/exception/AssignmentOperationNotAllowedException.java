package com.tradingacademy.api.exception;

public class AssignmentOperationNotAllowedException
        extends RuntimeException {

    public AssignmentOperationNotAllowedException(
            String message
    ) {
        super(message);
    }
}