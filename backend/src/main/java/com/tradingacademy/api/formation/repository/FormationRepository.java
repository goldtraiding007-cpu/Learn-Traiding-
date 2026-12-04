package com.tradingacademy.api.formation.repository;

import com.tradingacademy.api.formation.entity.Formation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FormationRepository
        extends JpaRepository<Formation, UUID> {

    @Query("""
            SELECT formation
            FROM Formation formation
            WHERE EXISTS (
                SELECT assignment.id
                FROM ContentAssignment assignment
                WHERE assignment.formation = formation
                  AND assignment.user.id = :userId
            )
            ORDER BY formation.createdAt DESC, formation.id DESC
            """)
    List<Formation> findAssignedTo(
            @Param("userId") UUID userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT formation
            FROM Formation formation
            WHERE formation.id = :id
            """)
    Optional<Formation> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT formation FROM Formation formation ORDER BY formation.id")
    List<Formation> findAllForRequirementsUpdate();
}