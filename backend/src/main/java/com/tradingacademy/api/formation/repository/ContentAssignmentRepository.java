package com.tradingacademy.api.formation.repository;

import com.tradingacademy.api.formation.entity.ContentAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ContentAssignmentRepository
        extends JpaRepository<ContentAssignment, UUID> {

    boolean existsByUser_IdAndFormation_Id(
            UUID userId,
            UUID formationId
    );
}