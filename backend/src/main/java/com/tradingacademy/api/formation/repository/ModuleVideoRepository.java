package com.tradingacademy.api.formation.repository;

import com.tradingacademy.api.formation.entity.ModuleVideo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ModuleVideoRepository
        extends JpaRepository<ModuleVideo, UUID> {

    List<ModuleVideo> findByModule_IdOrderByPositionAsc(UUID moduleId);

    Optional<ModuleVideo> findByIdAndModule_Id(
            UUID videoId,
            UUID moduleId
    );

    boolean existsByModule_Id(UUID moduleId);
}