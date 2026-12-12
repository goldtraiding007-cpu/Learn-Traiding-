package com.tradingacademy.api.learning.repository;

import com.tradingacademy.api.access.entity.FormationCompletion;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProgressCompletionRepository
        extends Repository<FormationCompletion, UUID> {

    @Modifying
    @Query(
            value = """
                    INSERT INTO formation_completions (
                        id,
                        user_id,
                        formation_id,
                        completed_at
                    )
                    VALUES (
                        :id,
                        :userId,
                        :formationId,
                        :completedAt
                    )
                    ON CONFLICT (user_id, formation_id)
                    DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("userId") UUID userId,
            @Param("formationId") UUID formationId,
            @Param("completedAt") Instant completedAt
    );

    @Query("""
            SELECT completion
            FROM FormationCompletion completion
            WHERE completion.user.id = :userId
              AND completion.formation.id IN :formationIds
            """)
    List<FormationCompletion> findForFormations(
            @Param("userId") UUID userId,
            @Param("formationIds") Collection<UUID> formationIds
    );
}