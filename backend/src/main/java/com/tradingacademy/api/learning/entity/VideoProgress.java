package com.tradingacademy.api.learning.entity;

import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "video_progress",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_video_progress_user_video",
                        columnNames = {"user_id", "video_id"}
                )
        }
)
public class VideoProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "video_id", nullable = false)
    private ModuleVideo video;

    @Column(
            name = "max_position_seconds",
            nullable = false,
            precision = 10,
            scale = 3
    )
    private BigDecimal maxPositionSeconds;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "last_watched_at", nullable = false)
    private Instant lastWatchedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected VideoProgress() {
    }

    public VideoProgress(
            UserAccount user,
            ModuleVideo video,
            Instant now
    ) {
        this.user = user;
        this.video = video;
        this.maxPositionSeconds = BigDecimal.ZERO;
        this.startedAt = now;
        this.lastWatchedAt = now;
    }

    public void recordPosition(
            BigDecimal position,
            BigDecimal duration,
            Instant now
    ) {
        if (position.compareTo(maxPositionSeconds) > 0) {
            maxPositionSeconds = position;
        }

        lastWatchedAt = now;

        if (
                completedAt == null
                        && duration != null
                        && duration.signum() > 0
        ) {
            BigDecimal threshold = duration.multiply(
                    new BigDecimal("0.90")
            );

            if (maxPositionSeconds.compareTo(threshold) >= 0) {
                completedAt = now;
            }
        }
    }

    public UUID getId() {
        return id;
    }

    public ModuleVideo getVideo() {
        return video;
    }

    public BigDecimal getMaxPositionSeconds() {
        return maxPositionSeconds;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getLastWatchedAt() {
        return lastWatchedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}