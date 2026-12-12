package com.tradingacademy.api.learning.repository;

import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.learning.dto.LearningVideoSummaryResponse;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningVideoRepository
        extends Repository<ModuleVideo, UUID> {

    /*
     * Projection limitée aux informations de navigation.
     * L'URL et le texte ne sont pas chargés dans cette réponse.
     */
    @Query("""
            SELECT
                video.module.id AS moduleId,
                video.id AS id,
                video.title AS title,
                video.position AS position
            FROM ModuleVideo video
            WHERE video.module.formation.id = :formationId
            ORDER BY video.module.position ASC, video.position ASC
            """)
    List<VideoNavigationRow> findNavigationByFormationId(
            @Param("formationId") UUID formationId
    );

    /*
     * Vérifier en une requête la relation :
     * formation -> module -> vidéo.
     */
    @Query("""
            SELECT video
            FROM ModuleVideo video
            WHERE video.id = :videoId
              AND video.module.id = :moduleId
              AND video.module.formation.id = :formationId
            """)
    Optional<ModuleVideo> findVideoInFormation(
            @Param("formationId") UUID formationId,
            @Param("moduleId") UUID moduleId,
            @Param("videoId") UUID videoId
    );

    interface VideoNavigationRow {

        UUID getModuleId();

        UUID getId();

        String getTitle();

        int getPosition();

        default LearningVideoSummaryResponse toResponse() {
            return new LearningVideoSummaryResponse(
                    getId(),
                    getTitle(),
                    getPosition()
            );
        }
    }
}