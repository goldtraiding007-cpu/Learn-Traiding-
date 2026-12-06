package com.tradingacademy.api.offer.exception;

public class OfferOperationNotAllowedException extends RuntimeException {

    public OfferOperationNotAllowedException(String message) {
        super(message);
    }
}