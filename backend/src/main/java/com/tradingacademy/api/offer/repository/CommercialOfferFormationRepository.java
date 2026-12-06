package com.tradingacademy.api.offer.repository;

import com.tradingacademy.api.offer.entity.CommercialOfferFormation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommercialOfferFormationRepository
        extends JpaRepository<CommercialOfferFormation, UUID> {

    @EntityGraph(attributePaths = "formation")
    List<CommercialOfferFormation> findByOffer_Id(UUID offerId);
}