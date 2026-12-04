package com.tradingacademy.api.formation.enums;

public enum FormationLevel {

    N1(1),
    N2(2),
    N3(3);

    private final int rank;

    FormationLevel(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }
}