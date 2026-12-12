package com.tradingacademy.api.learning.repository;

import com.tradingacademy.api.learning.entity.VideoProgress;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VideoProgressRepository
        extends JpaRepository<VideoProgress, UUID> {

    Optional<VideoProgress> findByUser_IdAndVideo_Id(
            UUID userId,
            UUID videoId
    );

    @EntityGraph(attributePaths = {"video"})
    @Query("""
            SELECT progress
            FROM VideoProgress progress
            WHERE progress.user.id = :userId
              AND progress.video.module.formation.id IN :formationIds
            """)
    List<VideoProgress> findForFormations(
            @Param("userId") UUID userId,
            @Param("formationIds") Collection<UUID> formationIds
    );
}