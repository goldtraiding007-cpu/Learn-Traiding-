package com.tradingacademy.api.formation.exception;

public class ModuleOperationNotAllowedException extends RuntimeException {

    public ModuleOperationNotAllowedException(String message) {
        super(message);
    }
}
