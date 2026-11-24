package com.tradingacademy.api.exception;

public class AccountOperationNotAllowedException
        extends RuntimeException {

    public AccountOperationNotAllowedException(String message) {
        super(message);
    }
}