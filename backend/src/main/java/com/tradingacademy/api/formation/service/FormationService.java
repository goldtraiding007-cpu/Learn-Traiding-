package com.tradingacademy.api.formation.service;

import com.tradingacademy.api.formation.exception.FormationNotFoundException;
import com.tradingacademy.api.formation.exception.FormationOperationNotAllowedException;
import com.tradingacademy.api.formation.dto.CreateFormationRequest;
import com.tradingacademy.api.formation.dto.FormationResponse;
import com.tradingacademy.api.formation.dto.UpdateFormationRequest;
import com.tradingacademy.api.formation.entity.ContentAssignment;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.enums.FormationStatus;
import com.tradingacademy.api.formation.repository.ContentAssignmentRepository;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.enums.Role;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class FormationService {

    private final FormationRepository formations;
    private final ContentAssignmentRepository assignments;
    private final UserAccountRepository users;

    public FormationService(
            FormationRepository formations,
            ContentAssignmentRepository assignments,
            UserAccountRepository users
    ) {
        this.formations = formations;
        this.assignments = assignments;
        this.users = users;
    }

    @Transactional
    public FormationResponse createFormation(
            CreateFormationRequest request,
            String currentUserEmail
    ) {
        UserAccount actor = findManager(currentUserEmail);

        Instant now = Instant.now();

        Formation formation = new Formation(
                request.title().strip(),
                request.description().strip(),
                actor,
                now
        );

        formations.saveAndFlush(formation);

        if (actor.getRole() == Role.CONTENT_MANAGER) {
            assignments.saveAndFlush(
                    new ContentAssignment(
                            actor,
                            formation,
                            now
                    )
            );
        }

        return FormationResponse.from(formation);
    }

    @Transactional(readOnly = true)
    public List<FormationResponse> getManageableFormations(
            String currentUserEmail
    ) {
        UserAccount actor = findManager(currentUserEmail);

        List<Formation> result;

        if (actor.getRole() == Role.ADMIN) {
            result = formations.findAll(
                    Sort.by(
                            Sort.Order.desc("createdAt"),
                            Sort.Order.desc("id")
                    )
            );
        } else {
            result = formations.findAssignedTo(actor.getId());
        }

        return result.stream()
                .map(FormationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public FormationResponse getFormationById(
            UUID id,
            String currentUserEmail
    ) {
        UserAccount actor = findManager(currentUserEmail);

        Formation formation = formations.findById(id)
                .orElseThrow(() -> new FormationNotFoundException(id));

        checkAccess(actor, formation);

        return FormationResponse.from(formation);
    }

    @Transactional
    public FormationResponse updateFormation(
            UUID id,
            UpdateFormationRequest request,
            String currentUserEmail
    ) {
        UserAccount actor = findManager(currentUserEmail);

        Formation formation = findForUpdate(id);

        checkAccess(actor, formation);
        requireNotArchived(formation);

        formation.updateInformation(
                request.title().strip(),
                request.description().strip(),
                Instant.now()
        );

        formations.flush();

        return FormationResponse.from(formation);
    }

    @Transactional
    public FormationResponse publishFormation(
            UUID id,
            String currentUserEmail
    ) {
        UserAccount actor = findManager(currentUserEmail);

        Formation formation = findForUpdate(id);

        checkAccess(actor, formation);
        requireNotArchived(formation);

        // Ne change pas la date lors d'une publication répétée.
        if (formation.getStatus() == FormationStatus.PUBLISHED) {
            return FormationResponse.from(formation);
        }

        if (formation.getTitle() == null
                || formation.getTitle().isBlank()) {
            throw new FormationOperationNotAllowedException(
                    "Une formation doit avoir un titre pour être publiée."
            );
        }

        // À compléter dans US08 / US09 :
        // vérifier les modules, les vidéos et leur état de traitement.

        formation.publish(Instant.now());
        formations.flush();

        return FormationResponse.from(formation);
    }

    @Transactional
    public FormationResponse archiveFormation(
            UUID id,
            String currentUserEmail
    ) {
        UserAccount actor = findManager(currentUserEmail);

        Formation formation = findForUpdate(id);

        checkAccess(actor, formation);

        // Archivage idempotent.
        if (formation.getStatus() != FormationStatus.ARCHIVED) {
            formation.archive(Instant.now());
            formations.flush();
        }

        return FormationResponse.from(formation);
    }

    private Formation findForUpdate(UUID id) {
        return formations.findByIdForUpdate(id)
                .orElseThrow(() -> new FormationNotFoundException(id));
    }

    private UserAccount findManager(String email) {
        return users.findByEmailIgnoreCase(email)
                .filter(user ->
                        user.getStatus() == AccountStatus.ACTIVE
                )
                .filter(user ->
                        user.getRole() == Role.ADMIN
                                || user.getRole() == Role.CONTENT_MANAGER
                )
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Cette opération nécessite un administrateur "
                                        + "ou un Content Manager actif."
                        )
                );
    }

    private void checkAccess(
            UserAccount actor,
            Formation formation
    ) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }

        boolean assigned = assignments
                .existsByUser_IdAndFormation_Id(
                        actor.getId(),
                        formation.getId()
                );

        if (!assigned) {
            throw new AccessDeniedException(
                    "Vous n'êtes pas affecté à cette formation."
            );
        }
    }

    private void requireNotArchived(Formation formation) {
        if (formation.getStatus() == FormationStatus.ARCHIVED) {
            throw new FormationOperationNotAllowedException(
                    "Une formation archivée ne peut plus être modifiée "
                            + "ou publiée."
            );
        }
    }
}