package com.tradingacademy.api.exception;

public class VideoOperationNotAllowedException extends RuntimeException {

    public VideoOperationNotAllowedException(String message) {
        super(message);
    }
}
