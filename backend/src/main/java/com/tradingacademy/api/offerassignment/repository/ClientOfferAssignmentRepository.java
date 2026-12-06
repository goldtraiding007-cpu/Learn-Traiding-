package com.tradingacademy.api.offerassignment.repository;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClientOfferAssignmentRepository
        extends JpaRepository<ClientOfferAssignment, UUID> {

    @EntityGraph(attributePaths = "formations")
    List<ClientOfferAssignment> findByClient_IdOrderByAssignedAtDescIdDesc(
            UUID clientId
    );

    @EntityGraph(attributePaths = "formations")
    Optional<ClientOfferAssignment> findByIdAndClient_Id(
            UUID assignmentId,
            UUID clientId
    );

    @EntityGraph(attributePaths = "formations")
    List<ClientOfferAssignment> findByClient_IdAndSourceOffer_Id(
            UUID clientId,
            UUID offerId
    );

    @EntityGraph(attributePaths = "formations")
    List<ClientOfferAssignment> findByClient_IdAndActivatedAtIsNull(
            UUID clientId
    );
}