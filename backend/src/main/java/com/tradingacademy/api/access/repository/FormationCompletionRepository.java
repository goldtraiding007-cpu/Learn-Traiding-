package com.tradingacademy.api.access.repository;

import com.tradingacademy.api.access.entity.FormationCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface FormationCompletionRepository
        extends JpaRepository<FormationCompletion, UUID> {

    @Query("""
            SELECT completion.formation.id
            FROM FormationCompletion completion
            WHERE completion.user.id = :userId
              AND completion.formation.id IN :formationIds
              AND completion.completedAt <= :evaluatedAt
            """)
    Set<UUID> findCompletedFormationIds(
            @Param("userId") UUID userId,
            @Param("formationIds") Collection<UUID> formationIds,
            @Param("evaluatedAt") Instant evaluatedAt
    );
}