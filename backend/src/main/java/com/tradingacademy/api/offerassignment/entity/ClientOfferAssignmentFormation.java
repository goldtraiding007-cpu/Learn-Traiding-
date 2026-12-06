package com.tradingacademy.api.offerassignment.entity;

import com.tradingacademy.api.formation.entity.Formation;
import jakarta.persistence.*;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import java.time.temporal.ChronoUnit;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "client_offer_assignment_formations")
public class ClientOfferAssignmentFormation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private ClientOfferAssignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @Column(name = "formation_title", nullable = false, length = 200)
    private String formationTitle;

    @Column(name = "access_duration_months", nullable = false)
    private int accessDurationMonths;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    protected ClientOfferAssignmentFormation() {
    }

    public ClientOfferAssignmentFormation(
            ClientOfferAssignment assignment,
            Formation formation,
            int accessDurationMonths
    ) {
        this.assignment = assignment;
        this.formation = formation;
        this.formationTitle = formation.getTitle();
        this.accessDurationMonths = accessDurationMonths;
    }

    public void activate(Instant instant) {
        if (startsAt != null) {
            return;
        }

        startsAt = instant;

        expiresAt = instant.atZone(ZoneOffset.UTC)
                .plusMonths(accessDurationMonths)
                .toInstant();
    }

    public OfferAssignmentStatus statusAt(Instant instant) {
        if (startsAt == null || instant.isBefore(startsAt)) {
            return OfferAssignmentStatus.PENDING_ACTIVATION;
        }

        if (expiresAt == null) {
            throw new IllegalStateException(
                    "Un droit démarré doit posséder une date de fin."
            );
        }

        return instant.isBefore(expiresAt)
                ? OfferAssignmentStatus.ACTIVE
                : OfferAssignmentStatus.EXPIRED;
    }

    public boolean isActiveAt(Instant instant) {
        return statusAt(instant) == OfferAssignmentStatus.ACTIVE;
    }

    public boolean expiresSoonAt(Instant instant, int thresholdDays) {
        if (!isActiveAt(instant)) {
            return false;
        }

        Instant threshold = instant.plus(
                thresholdDays,
                ChronoUnit.DAYS
        );

        return !expiresAt.isAfter(threshold);
    }

    public UUID getId() {
        return id;
    }

    public Formation getFormation() {
        return formation;
    }

    public String getFormationTitle() {
        return formationTitle;
    }

    public int getAccessDurationMonths() {
        return accessDurationMonths;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}