package com.tradingacademy.api.formation.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "module_videos")
public class ModuleVideo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private FormationModule module;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "video_url", nullable = false, length = 2048)
    private String videoUrl;

    @Column(
            name = "associated_text",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String associatedText;

    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "duration_seconds", precision = 10, scale = 3)
    private BigDecimal durationSeconds;

    protected ModuleVideo() {
    }

    public ModuleVideo(
            FormationModule module,
            String title,
            String videoUrl,
            String associatedText,
            int position,
            Instant now
    ) {
        this.module = module;
        this.title = title;
        this.videoUrl = videoUrl;
        this.associatedText = associatedText;
        this.position = position;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateInformation(
            String title,
            String videoUrl,
            String associatedText,
            Instant now
    ) {
        this.title = title;
        this.videoUrl = videoUrl;
        this.associatedText = associatedText;
        this.updatedAt = now;
    }

    public void changePosition(int position, Instant now) {
        if (this.position != position) {
            this.position = position;
            this.updatedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public FormationModule getModule() {
        return module;
    }

    public String getTitle() {
        return title;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public String getAssociatedText() {
        return associatedText;
    }

    public int getPosition() {
        return position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public BigDecimal getDurationSeconds() {
        return durationSeconds;
    }

    public void updateDuration(
            BigDecimal durationSeconds,
            Instant now
    ) {
        this.durationSeconds = durationSeconds;
        this.updatedAt = now;
    }
}