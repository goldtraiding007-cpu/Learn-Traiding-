package com.tradingacademy.api.formation.exception;

import java.util.UUID;

public class FormationNotFoundException extends RuntimeException {

    public FormationNotFoundException(UUID formationId) {
        super("Formation introuvable avec l'ID : " + formationId);
    }
}