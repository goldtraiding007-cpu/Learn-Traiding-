package com.tradingacademy.api.offer.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "commercial_offers")
public class CommercialOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, length = 3)
    private String currency = "MAD";

    @Column(name = "coaching_included", nullable = false)
    private boolean coachingIncluded;

    @Column(name = "coaching_sessions", nullable = false)
    private int coachingSessions;

    @Column(
            name = "coaching_description",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String coachingDescription;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CommercialOffer() {
    }

    public CommercialOffer(
            String name,
            String description,
            BigDecimal price,
            boolean coachingIncluded,
            int coachingSessions,
            String coachingDescription,
            Instant now
    ) {
        this.createdAt = now;

        updateInformation(
                name,
                description,
                price,
                coachingIncluded,
                coachingSessions,
                coachingDescription,
                now
        );
    }

    public void updateInformation(
            String name,
            String description,
            BigDecimal price,
            boolean coachingIncluded,
            int coachingSessions,
            String coachingDescription,
            Instant now
    ) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.coachingIncluded = coachingIncluded;
        this.coachingSessions = coachingSessions;
        this.coachingDescription = coachingDescription;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
    }

    public boolean isCoachingIncluded() {
        return coachingIncluded;
    }

    public int getCoachingSessions() {
        return coachingSessions;
    }

    public String getCoachingDescription() {
        return coachingDescription;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}