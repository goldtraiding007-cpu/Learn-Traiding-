package com.tradingacademy.api.learning.exception;

public class LearningContentNotFoundException
        extends RuntimeException {

    public LearningContentNotFoundException() {
        super("Contenu introuvable.");
    }
}