package com.tradingacademy.api.access.entity;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "formation_completions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_formation_completions_user_formation",
                columnNames = {"user_id", "formation_id"}
        )
)
public class FormationCompletion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    protected FormationCompletion() {
    }

    public FormationCompletion(
            UserAccount user,
            Formation formation,
            Instant completedAt
    ) {
        this.user = user;
        this.formation = formation;
        this.completedAt = completedAt;
    }

    public UUID getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public Formation getFormation() {
        return formation;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}