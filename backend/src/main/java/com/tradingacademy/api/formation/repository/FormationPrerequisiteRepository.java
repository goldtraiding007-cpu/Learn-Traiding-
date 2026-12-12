package com.tradingacademy.api.formation.repository;

import com.tradingacademy.api.formation.entity.FormationPrerequisite;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FormationPrerequisiteRepository
        extends JpaRepository<FormationPrerequisite, UUID> {

    @EntityGraph(attributePaths = "prerequisiteFormation")
    List<FormationPrerequisite> findByFormation_Id(
            UUID formationId
    );

    @EntityGraph(attributePaths = "formation")
    List<FormationPrerequisite> findByPrerequisiteFormation_Id(
            UUID prerequisiteFormationId
    );

    @EntityGraph(attributePaths = {
            "formation",
            "prerequisiteFormation"
    })
    List<FormationPrerequisite> findByFormation_IdIn(
            Collection<UUID> formationIds
    );
}