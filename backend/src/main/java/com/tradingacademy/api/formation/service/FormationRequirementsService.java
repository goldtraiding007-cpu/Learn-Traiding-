package com.tradingacademy.api.formation.service;

import com.tradingacademy.api.formation.dto.FormationRequirementsResponse;
import com.tradingacademy.api.formation.dto.PrerequisiteOptionResponse;
import com.tradingacademy.api.formation.dto.UpdateFormationRequirementsRequest;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.FormationPrerequisite;
import com.tradingacademy.api.formation.enums.FormationLevel;
import com.tradingacademy.api.formation.exception.FormationRequirementsNotFoundException;
import com.tradingacademy.api.formation.exception.FormationRequirementsOperationNotAllowedException;
import com.tradingacademy.api.formation.repository.ContentAssignmentRepository;
import com.tradingacademy.api.formation.repository.FormationPrerequisiteRepository;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class FormationRequirementsService {

    private final FormationRepository formations;
    private final FormationPrerequisiteRepository prerequisites;
    private final ContentAssignmentRepository assignments;
    private final UserAccountRepository users;

    public FormationRequirementsService(
            FormationRepository formations,
            FormationPrerequisiteRepository prerequisites,
            ContentAssignmentRepository assignments,
            UserAccountRepository users
    ) {
        this.formations = formations;
        this.prerequisites = prerequisites;
        this.assignments = assignments;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public FormationRequirementsResponse get(
            UUID formationId,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);
        Formation formation = findFormation(formationId);

        checkAccess(manager, formation);

        return toResponse(
                formation,
                prerequisites.findByFormation_Id(formationId)
        );
    }

    @Transactional(readOnly = true)
    public List<PrerequisiteOptionResponse> getOptions(
            UUID formationId,
            FormationLevel requestedLevel,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);
        Formation formation = findFormation(formationId);

        checkAccess(manager, formation);

        return formations.findAll().stream()
                .filter(candidate ->
                        !candidate.getId().equals(formationId)
                )
                .filter(candidate ->
                        !"ARCHIVED".equals(candidate.getStatus().name())
                )
                .filter(candidate ->
                        candidate.getLevel().getRank()
                                < requestedLevel.getRank()
                )
                .sorted(
                        Comparator.comparingInt(
                                (Formation candidate) ->
                                        candidate.getLevel().getRank()
                        ).thenComparing(
                                Formation::getTitle,
                                String.CASE_INSENSITIVE_ORDER
                        ).thenComparing(Formation::getId)
                )
                .map(PrerequisiteOptionResponse::from)
                .toList();
    }

    @Transactional
    public FormationRequirementsResponse update(
            UUID formationId,
            UpdateFormationRequirementsRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        // Toutes les configurations de prérequis prennent les mêmes
        // verrous avant de lire ou modifier les dépendances.
        List<Formation> lockedFormations =
                formations.findAllForRequirementsUpdate();

        Map<UUID, Formation> formationsById = new HashMap<>();

        for (Formation formation : lockedFormations) {
            formationsById.put(formation.getId(), formation);
        }

        Formation formation = formationsById.get(formationId);

        if (formation == null) {
            throw new FormationRequirementsNotFoundException(
                    "Formation introuvable."
            );
        }

        checkAccess(manager, formation);
        checkEditable(formation);

        List<UUID> requestedIds = request.prerequisiteIds();
        Set<UUID> requestedSet = new HashSet<>(requestedIds);

        if (requestedSet.size() != requestedIds.size()) {
            throw operationNotAllowed(
                    "La liste des prérequis contient des doublons."
            );
        }

        if (requestedSet.contains(formationId)) {
            throw operationNotAllowed(
                    "Une formation ne peut pas être son propre prérequis."
            );
        }

        List<FormationPrerequisite> existing =
                prerequisites.findByFormation_Id(formationId);

        Map<UUID, FormationPrerequisite> existingByPrerequisite =
                new HashMap<>();

        for (FormationPrerequisite link : existing) {
            existingByPrerequisite.put(
                    link.getPrerequisiteFormation().getId(),
                    link
            );
        }

        List<Formation> selectedFormations = new ArrayList<>();

        for (UUID prerequisiteId : requestedIds) {
            Formation candidate = formationsById.get(prerequisiteId);

            if (candidate == null) {
                throw new FormationRequirementsNotFoundException(
                        "Une formation sélectionnée comme prérequis "
                                + "est introuvable."
                );
            }

            boolean alreadyAssociated =
                    existingByPrerequisite.containsKey(prerequisiteId);

            if (
                    "ARCHIVED".equals(candidate.getStatus().name())
                            && !alreadyAssociated
            ) {
                throw operationNotAllowed(
                        "Une formation archivée ne peut pas être ajoutée "
                                + "comme nouveau prérequis : "
                                + candidate.getTitle()
                );
            }

            if (
                    candidate.getLevel().getRank()
                            >= request.level().getRank()
            ) {
                throw operationNotAllowed(
                        "Le prérequis « " + candidate.getTitle()
                                + " » doit avoir un niveau inférieur à "
                                + request.level() + "."
                );
            }

            selectedFormations.add(candidate);
        }

        // Le niveau proposé doit aussi rester compatible avec
        // toutes les formations utilisant celle-ci comme prérequis.
        List<FormationPrerequisite> dependentLinks =
                prerequisites.findByPrerequisiteFormation_Id(formationId);

        for (FormationPrerequisite link : dependentLinks) {
            Formation dependent = link.getFormation();

            if (
                    request.level().getRank()
                            >= dependent.getLevel().getRank()
            ) {
                throw operationNotAllowed(
                        "Ce niveau est incompatible avec la formation « "
                                + dependent.getTitle()
                                + " », qui utilise cette formation comme prérequis."
                );
            }
        }

        // Vérification explicite de l'absence de cycle.
        checkNoCycle(formationId, requestedSet);

        List<FormationPrerequisite> removed = existing.stream()
                .filter(link ->
                        !requestedSet.contains(
                                link.getPrerequisiteFormation().getId()
                        )
                )
                .toList();

        prerequisites.deleteAll(removed);

        List<FormationPrerequisite> finalLinks = new ArrayList<>();

        for (Formation candidate : selectedFormations) {
            FormationPrerequisite link =
                    existingByPrerequisite.get(candidate.getId());

            if (link == null) {
                link = prerequisites.save(
                        new FormationPrerequisite(formation, candidate)
                );
            }

            finalLinks.add(link);
        }

        formation.updateRequirementsLevel(
                request.level(),
                Instant.now()
        );

        prerequisites.flush();
        formations.flush();

        return toResponse(formation, finalLinks);
    }

    private void checkNoCycle(
            UUID formationId,
            Set<UUID> requestedPrerequisites
    ) {
        Map<UUID, Set<UUID>> graph = new HashMap<>();

        for (FormationPrerequisite link : prerequisites.findAll()) {
            graph.computeIfAbsent(
                    link.getFormation().getId(),
                    ignored -> new HashSet<>()
            ).add(link.getPrerequisiteFormation().getId());
        }

        // Remplacer les anciennes relations par la configuration demandée.
        graph.put(formationId, new HashSet<>(requestedPrerequisites));

        Deque<UUID> pending = new ArrayDeque<>(requestedPrerequisites);
        Set<UUID> visited = new HashSet<>();

        while (!pending.isEmpty()) {
            UUID current = pending.removeFirst();

            if (current.equals(formationId)) {
                throw operationNotAllowed(
                        "Cette configuration crée une dépendance circulaire."
                );
            }

            if (visited.add(current)) {
                pending.addAll(
                        graph.getOrDefault(current, Set.of())
                );
            }
        }
    }

    private FormationRequirementsResponse toResponse(
            Formation formation,
            List<FormationPrerequisite> links
    ) {
        List<PrerequisiteOptionResponse> selected = links.stream()
                .map(FormationPrerequisite::getPrerequisiteFormation)
                .sorted(
                        Comparator.comparingInt(
                                (Formation candidate) ->
                                        candidate.getLevel().getRank()
                        ).thenComparing(
                                Formation::getTitle,
                                String.CASE_INSENSITIVE_ORDER
                        ).thenComparing(Formation::getId)
                )
                .map(PrerequisiteOptionResponse::from)
                .toList();

        return new FormationRequirementsResponse(
                formation.getId(),
                formation.getLevel(),
                selected
        );
    }

    private UserAccount findManager(String authenticatedEmail) {
        UserAccount account = users
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        boolean active =
                "ACTIVE".equals(account.getStatus().name());

        boolean authorizedRole =
                "ADMIN".equals(account.getRole().name())
                        || "CONTENT_MANAGER".equals(account.getRole().name());

        if (!active || !authorizedRole) {
            throw new AccessDeniedException("Accès interdit.");
        }

        return account;
    }

    private Formation findFormation(UUID formationId) {
        return formations.findById(formationId)
                .orElseThrow(() ->
                        new FormationRequirementsNotFoundException(
                                "Formation introuvable."
                        )
                );
    }

    private void checkAccess(
            UserAccount manager,
            Formation formation
    ) {
        if ("ADMIN".equals(manager.getRole().name())) {
            return;
        }

        boolean assigned = assignments.existsByUser_IdAndFormation_Id(
                manager.getId(),
                formation.getId()
        );

        if (!assigned) {
            throw new AccessDeniedException(
                    "Vous n'êtes pas affecté à cette formation."
            );
        }
    }

    private void checkEditable(Formation formation) {
        if ("ARCHIVED".equals(formation.getStatus().name())) {
            throw operationNotAllowed(
                    "Le niveau et les prérequis d'une formation "
                            + "archivée ne peuvent plus être modifiés."
            );
        }
    }

    private FormationRequirementsOperationNotAllowedException
    operationNotAllowed(String message) {
        return new FormationRequirementsOperationNotAllowedException(
                message
        );
    }
}