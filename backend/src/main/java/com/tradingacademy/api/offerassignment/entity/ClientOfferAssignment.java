package com.tradingacademy.api.offerassignment.entity;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.offer.entity.CommercialOffer;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "client_offer_assignments")
public class ClientOfferAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private UserAccount client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_offer_id", nullable = false)
    private CommercialOffer sourceOffer;

    @Column(name = "offer_name", nullable = false, length = 200)
    private String offerName;

    @Column(
            name = "offer_description",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String offerDescription;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, length = 3)
    private String currency;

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_by", nullable = false)
    private UserAccount assignedBy;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @OneToMany(
            mappedBy = "assignment",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ClientOfferAssignmentFormation> formations =
            new ArrayList<>();

    protected ClientOfferAssignment() {
    }

    public ClientOfferAssignment(
            UserAccount client,
            CommercialOffer sourceOffer,
            UserAccount assignedBy,
            Instant assignedAt
    ) {
        this.client = client;
        this.sourceOffer = sourceOffer;
        this.assignedBy = assignedBy;
        this.assignedAt = assignedAt;

        this.offerName = sourceOffer.getName();
        this.offerDescription = sourceOffer.getDescription();
        this.price = sourceOffer.getPrice();
        this.currency = sourceOffer.getCurrency();
        this.coachingIncluded = sourceOffer.isCoachingIncluded();
        this.coachingSessions = sourceOffer.getCoachingSessions();
        this.coachingDescription = sourceOffer.getCoachingDescription();
    }

    public void addFormation(
            Formation formation,
            int accessDurationMonths
    ) {
        formations.add(
                new ClientOfferAssignmentFormation(
                        this,
                        formation,
                        accessDurationMonths
                )
        );
    }

    public void activate(Instant instant) {
        if (activatedAt != null) {
            return;
        }

        activatedAt = instant;

        for (ClientOfferAssignmentFormation formation : formations) {
            formation.activate(instant);
        }
    }

    public OfferAssignmentStatus statusAt(Instant instant) {
        if (activatedAt == null) {
            return OfferAssignmentStatus.PENDING_ACTIVATION;
        }

        boolean anyActive = formations.stream()
                .anyMatch(formation -> formation.isActiveAt(instant));

        return anyActive
                ? OfferAssignmentStatus.ACTIVE
                : OfferAssignmentStatus.EXPIRED;
    }

    public UUID getId() {
        return id;
    }

    public UserAccount getClient() {
        return client;
    }

    public CommercialOffer getSourceOffer() {
        return sourceOffer;
    }

    public String getOfferName() {
        return offerName;
    }

    public String getOfferDescription() {
        return offerDescription;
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

    public UserAccount getAssignedBy() {
        return assignedBy;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getActivatedAt() {
        return activatedAt;
    }

    public List<ClientOfferAssignmentFormation> getFormations() {
        return List.copyOf(formations);
    }
}