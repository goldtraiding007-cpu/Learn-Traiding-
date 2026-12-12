package com.tradingacademy.api.learning.exception;

public class PlaybackPositionConflictException extends RuntimeException {

    public PlaybackPositionConflictException() {
        super(
                "La position a été modifiée par un autre lecteur. "
                        + "Rechargez la position avant de poursuivre."
        );
    }
}