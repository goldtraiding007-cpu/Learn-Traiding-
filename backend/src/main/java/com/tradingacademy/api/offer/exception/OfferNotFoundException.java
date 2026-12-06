package com.tradingacademy.api.offer.exception;

public class OfferNotFoundException extends RuntimeException {

    public OfferNotFoundException() {
        super("Offre commerciale introuvable.");
    }
}