package com.tradingacademy.api.offer.entity;

import com.tradingacademy.api.formation.entity.Formation;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(
        name = "commercial_offer_formations",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_commercial_offer_formations_pair",
                columnNames = {"offer_id", "formation_id"}
        )
)
public class CommercialOfferFormation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id", nullable = false)
    private CommercialOffer offer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @Column(name = "access_duration_months", nullable = false)
    private int accessDurationMonths;

    protected CommercialOfferFormation() {
    }

    public CommercialOfferFormation(
            CommercialOffer offer,
            Formation formation,
            int accessDurationMonths
    ) {
        this.offer = offer;
        this.formation = formation;
        this.accessDurationMonths = accessDurationMonths;
    }

    public void updateAccessDurationMonths(int accessDurationMonths) {
        this.accessDurationMonths = accessDurationMonths;
    }

    public UUID getId() {
        return id;
    }

    public CommercialOffer getOffer() {
        return offer;
    }

    public Formation getFormation() {
        return formation;
    }

    public int getAccessDurationMonths() {
        return accessDurationMonths;
    }
}