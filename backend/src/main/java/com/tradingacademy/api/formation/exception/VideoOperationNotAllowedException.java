package com.tradingacademy.api.formation.exception;

public class VideoOperationNotAllowedException extends RuntimeException {

    public VideoOperationNotAllowedException(String message) {
        super(message);
    }
}
