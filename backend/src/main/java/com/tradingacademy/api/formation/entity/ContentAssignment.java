package com.tradingacademy.api.formation.entity;

import com.tradingacademy.api.user.entity.UserAccount;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "content_assignments",
        uniqueConstraints = @UniqueConstraint(
                name = "ux_content_assignments_user_formation",
                columnNames = {"user_id", "formation_id"}
        )
)
public class ContentAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected ContentAssignment() {
    }

    public ContentAssignment(
            UserAccount user,
            Formation formation,
            Instant assignedAt
    ) {
        this.user = user;
        this.formation = formation;
        this.assignedAt = assignedAt;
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

    public Instant getAssignedAt() {
        return assignedAt;
    }
}