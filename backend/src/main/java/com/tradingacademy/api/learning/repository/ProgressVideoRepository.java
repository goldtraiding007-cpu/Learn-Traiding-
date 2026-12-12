package com.tradingacademy.api.learning.repository;

import com.tradingacademy.api.formation.entity.ModuleVideo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProgressVideoRepository
        extends Repository<ModuleVideo, UUID> {

    @EntityGraph(attributePaths = {
            "module",
            "module.formation"
    })
    @Query("""
            SELECT video
            FROM ModuleVideo video
            WHERE video.module.formation.id IN :formationIds
            ORDER BY
                video.module.position ASC,
                video.position ASC,
                video.id ASC
            """)
    List<ModuleVideo> findForFormations(
            @Param("formationIds") Collection<UUID> formationIds
    );
}