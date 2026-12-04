package com.tradingacademy.api.exception;

public class ModuleOperationNotAllowedException extends RuntimeException {

    public ModuleOperationNotAllowedException(String message) {
        super(message);
    }
}
