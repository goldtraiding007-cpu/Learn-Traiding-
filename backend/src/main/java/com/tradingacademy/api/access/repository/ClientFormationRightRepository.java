package com.tradingacademy.api.access.repository;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignmentFormation;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ClientFormationRightRepository
        extends Repository<ClientOfferAssignmentFormation, UUID> {

    @Query("""
            SELECT access
            FROM ClientOfferAssignmentFormation access
            JOIN FETCH access.formation
            JOIN access.assignment assignment
            WHERE assignment.client.id = :clientId
              AND access.formation.id = :formationId
            """)
    List<ClientOfferAssignmentFormation> findForClientAndFormation(
            @Param("clientId") UUID clientId,
            @Param("formationId") UUID formationId
    );

    @Query("""
        SELECT access
        FROM ClientOfferAssignmentFormation access
        JOIN FETCH access.formation
        JOIN access.assignment assignment
        WHERE assignment.client.id = :clientId
        """)
    List<ClientOfferAssignmentFormation> findByClientId(
            @Param("clientId") UUID clientId
    );
}