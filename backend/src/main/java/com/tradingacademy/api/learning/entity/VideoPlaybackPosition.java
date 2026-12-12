package com.tradingacademy.api.learning.entity;

import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "video_playback_positions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_video_playback_positions_user_video",
                columnNames = {"user_id", "video_id"}
        )
)
public class VideoPlaybackPosition {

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
            name = "position_seconds",
            nullable = false,
            precision = 10,
            scale = 3
    )
    private BigDecimal positionSeconds;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected VideoPlaybackPosition() {
    }

    public VideoPlaybackPosition(
            UserAccount user,
            ModuleVideo video,
            BigDecimal positionSeconds,
            Instant now
    ) {
        this.user = user;
        this.video = video;
        this.positionSeconds = positionSeconds;
        this.updatedAt = now;
    }

    public void updatePosition(
            BigDecimal positionSeconds,
            Instant now
    ) {
        this.positionSeconds = positionSeconds;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public BigDecimal getPositionSeconds() {
        return positionSeconds;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }
}