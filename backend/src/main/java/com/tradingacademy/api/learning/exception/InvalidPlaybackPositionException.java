package com.tradingacademy.api.learning.exception;

public class InvalidPlaybackPositionException extends RuntimeException {

    public InvalidPlaybackPositionException() {
        super("La position de lecture est invalide.");
    }
}