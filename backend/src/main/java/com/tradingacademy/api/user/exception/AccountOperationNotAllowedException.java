package com.tradingacademy.api.user.exception;

public class AccountOperationNotAllowedException
        extends RuntimeException {

    public AccountOperationNotAllowedException(String message) {
        super(message);
    }
}