package com.tradingacademy.api.formation.service;

import com.tradingacademy.api.formation.exception.AssignmentOperationNotAllowedException;
import com.tradingacademy.api.formation.exception.FormationNotFoundException;
import com.tradingacademy.api.user.exception.UserNotFoundException;
import com.tradingacademy.api.formation.dto.AssignContentManagerRequest;
import com.tradingacademy.api.formation.dto.ContentAssignmentResponse;
import com.tradingacademy.api.formation.dto.ContentManagerOptionResponse;
import com.tradingacademy.api.formation.entity.ContentAssignment;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.enums.FormationStatus;
import com.tradingacademy.api.formation.repository.ContentAssignmentRepository;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class ContentAssignmentService {

    private final ContentAssignmentRepository assignments;
    private final FormationRepository formations;
    private final UserAccountRepository users;

    public ContentAssignmentService(
            ContentAssignmentRepository assignments,
            FormationRepository formations,
            UserAccountRepository users
    ) {
        this.assignments = assignments;
        this.formations = formations;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<ContentManagerOptionResponse>
    getAssignableContentManagers() {

        return users
                .findByRoleAndStatusOrderByLastNameAscFirstNameAsc(
                        Role.CONTENT_MANAGER,
                        AccountStatus.ACTIVE
                )
                .stream()
                .map(ContentManagerOptionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ContentAssignmentResponse> getAssignments(
            UUID formationId
    ) {
        if (!formations.existsById(formationId)) {
            throw new FormationNotFoundException(formationId);
        }

        // Ne filtre pas les comptes désactivés ou ayant changé de rôle.
        // L'admin doit pouvoir voir et retirer ces anciennes affectations.
        return assignments
                .findByFormation_IdOrderByAssignedAtAsc(formationId)
                .stream()
                .map(ContentAssignmentResponse::from)
                .toList();
    }

    @Transactional
    public ContentAssignmentResponse assignContentManager(
            UUID formationId,
            AssignContentManagerRequest request
    ) {
        // Ordre de verrouillage : formation, puis compte.
        Formation formation = findFormationForUpdate(formationId);

        requireEditableAssignments(formation);

        UserAccount user = users
                .findByIdForUpdate(request.userId())
                .orElseThrow(UserNotFoundException::new);

        if (user.getRole() != Role.CONTENT_MANAGER
                || user.getStatus() != AccountStatus.ACTIVE) {
            throw new AssignmentOperationNotAllowedException(
                    "Seul un Content Manager actif peut être affecté "
                            + "à une formation."
            );
        }

        boolean alreadyAssigned = assignments
                .existsByUser_IdAndFormation_Id(
                        user.getId(),
                        formationId
                );

        if (alreadyAssigned) {
            throw new AssignmentOperationNotAllowedException(
                    "Ce Content Manager est déjà affecté à cette formation."
            );
        }

        ContentAssignment assignment = new ContentAssignment(
                user,
                formation,
                Instant.now()
        );

        assignments.saveAndFlush(assignment);

        return ContentAssignmentResponse.from(assignment);
    }

    @Transactional
    public void removeAssignment(
            UUID formationId,
            UUID userId
    ) {
        Formation formation = findFormationForUpdate(formationId);

        requireEditableAssignments(formation);

        // Aucun contrôle de rôle ou de statut sur le compte cible :
        // une ancienne affectation doit pouvoir être retirée.
        assignments
                .findByUser_IdAndFormation_Id(userId, formationId)
                .ifPresent(assignment -> {
                    assignments.delete(assignment);
                    assignments.flush();
                });

        // Si l'affectation est déjà absente, l'opération réussit aussi.
    }

    private Formation findFormationForUpdate(UUID formationId) {
        return formations
                .findByIdForUpdate(formationId)
                .orElseThrow(() -> new FormationNotFoundException(formationId));
    }

    private void requireEditableAssignments(Formation formation) {
        if (formation.getStatus() == FormationStatus.ARCHIVED) {
            throw new AssignmentOperationNotAllowedException(
                    "Les affectations d'une formation archivée "
                            + "ne peuvent plus être modifiées."
            );
        }
    }
}