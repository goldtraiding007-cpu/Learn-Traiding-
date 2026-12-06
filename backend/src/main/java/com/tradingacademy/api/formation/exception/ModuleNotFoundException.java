package com.tradingacademy.api.formation.exception;

public class ModuleNotFoundException extends RuntimeException {

    public ModuleNotFoundException() {
        super("Module introuvable dans cette formation.");
    }
}