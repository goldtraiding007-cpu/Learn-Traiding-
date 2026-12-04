package com.tradingacademy.api.formation.entity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(
        name = "formation_prerequisites",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_formation_prerequisites_pair",
                columnNames = {
                        "formation_id",
                        "prerequisite_formation_id"
                }
        )
)
public class FormationPrerequisite {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "formation_id", nullable = false)
    private Formation formation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "prerequisite_formation_id",
            nullable = false
    )
    private Formation prerequisiteFormation;

    protected FormationPrerequisite() {
    }

    public FormationPrerequisite(
            Formation formation,
            Formation prerequisiteFormation
    ) {
        this.formation = formation;
        this.prerequisiteFormation = prerequisiteFormation;
    }

    public UUID getId() {
        return id;
    }

    public Formation getFormation() {
        return formation;
    }

    public Formation getPrerequisiteFormation() {
        return prerequisiteFormation;
    }
}