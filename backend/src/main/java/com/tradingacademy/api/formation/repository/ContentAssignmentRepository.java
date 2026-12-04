package com.tradingacademy.api.formation.repository;

import com.tradingacademy.api.formation.entity.ContentAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContentAssignmentRepository
        extends JpaRepository<ContentAssignment, UUID> {

    // Utilisée par les contrôles d'accès d'US07.
    boolean existsByUser_IdAndFormation_Id(
            UUID userId,
            UUID formationId
    );

    @EntityGraph(attributePaths = "user")
    List<ContentAssignment> findByFormation_IdOrderByAssignedAtAsc(
            UUID formationId
    );

    Optional<ContentAssignment> findByUser_IdAndFormation_Id(
            UUID userId,
            UUID formationId
    );
}