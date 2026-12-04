package com.tradingacademy.api.formation.repository;

import com.tradingacademy.api.formation.entity.FormationModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FormationModuleRepository
        extends JpaRepository<FormationModule, UUID> {

    List<FormationModule> findByFormation_IdOrderByPositionAsc(
            UUID formationId
    );

    Optional<FormationModule> findByIdAndFormation_Id(
            UUID moduleId,
            UUID formationId
    );
}