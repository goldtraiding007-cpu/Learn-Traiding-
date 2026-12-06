package com.tradingacademy.api.offer.repository;

import com.tradingacademy.api.offer.entity.CommercialOffer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommercialOfferRepository
        extends JpaRepository<CommercialOffer, UUID> {

    List<CommercialOffer> findAllByOrderByCreatedAtDescIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT offer FROM CommercialOffer offer WHERE offer.id = :id")
    Optional<CommercialOffer> findByIdForUpdate(
            @Param("id") UUID id
    );
}