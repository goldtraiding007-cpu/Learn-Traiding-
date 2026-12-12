package com.tradingacademy.api.learning.repository;

import com.tradingacademy.api.learning.entity.VideoPlaybackPosition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VideoPlaybackPositionRepository
        extends JpaRepository<VideoPlaybackPosition, UUID> {

    Optional<VideoPlaybackPosition> findByUser_IdAndVideo_Id(
            UUID userId,
            UUID videoId
    );
}