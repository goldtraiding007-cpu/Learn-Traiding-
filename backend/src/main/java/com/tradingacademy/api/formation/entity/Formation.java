package com.tradingacademy.api.formation.entity;

import com.tradingacademy.api.formation.enums.FormationStatus;
import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.*;
import com.tradingacademy.api.formation.enums.FormationLevel;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "formations")
public class Formation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FormationStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    private UserAccount createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 10)
    private FormationLevel level = FormationLevel.N1;

    protected Formation() {
    }

    public Formation(
            String title,
            String description,
            UserAccount createdBy,
            Instant now
    ) {
        this.title = title;
        this.description = description;
        this.createdBy = createdBy;

        this.status = FormationStatus.DRAFT;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateInformation(
            String title,
            String description,
            Instant now
    ) {
        this.title = title;
        this.description = description;
        this.updatedAt = now;
    }

    public void publish(Instant now) {
        this.status = FormationStatus.PUBLISHED;
        this.publishedAt = now;
        this.updatedAt = now;
    }

    public void archive(Instant now) {
        this.status = FormationStatus.ARCHIVED;
        this.archivedAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public FormationStatus getStatus() {
        return status;
    }

    public UserAccount getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }

    public FormationLevel getLevel() {
        return level;
    }

    public void updateRequirementsLevel(
            FormationLevel level,
            Instant now
    ) {
        this.level = level;
        this.updatedAt = now;
    }
}