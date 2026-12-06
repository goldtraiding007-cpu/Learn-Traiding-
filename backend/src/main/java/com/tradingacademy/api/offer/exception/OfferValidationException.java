package com.tradingacademy.api.offer.exception;

import java.util.Map;

public class OfferValidationException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public OfferValidationException(
            String field,
            String message
    ) {
        super(message);
        this.fieldErrors = Map.of(field, message);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}