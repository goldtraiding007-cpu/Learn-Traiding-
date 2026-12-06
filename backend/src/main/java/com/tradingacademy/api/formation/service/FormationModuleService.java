package com.tradingacademy.api.formation.service;

import com.tradingacademy.api.formation.exception.FormationNotFoundException;
import com.tradingacademy.api.formation.dto.CreateModuleRequest;
import com.tradingacademy.api.formation.dto.ModuleResponse;
import com.tradingacademy.api.formation.dto.ReorderModulesRequest;
import com.tradingacademy.api.formation.dto.UpdateModuleRequest;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.FormationModule;
import com.tradingacademy.api.formation.exception.ModuleNotFoundException;
import com.tradingacademy.api.formation.exception.ModuleOperationNotAllowedException;
import com.tradingacademy.api.formation.repository.ContentAssignmentRepository;
import com.tradingacademy.api.formation.repository.FormationModuleRepository;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.formation.repository.ModuleVideoRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class FormationModuleService {

    private final FormationRepository formations;
    private final FormationModuleRepository modules;
    private final ContentAssignmentRepository assignments;
    private final UserAccountRepository users;
    private final ModuleVideoRepository videos;

    public FormationModuleService(
            FormationRepository formations,
            FormationModuleRepository modules,
            ContentAssignmentRepository assignments,
            UserAccountRepository users,
            ModuleVideoRepository videos
    ) {
        this.formations = formations;
        this.modules = modules;
        this.assignments = assignments;
        this.users = users;
        this.videos = videos;
    }

    @Transactional(readOnly = true)
    public List<ModuleResponse> list(
            UUID formationId,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = formations.findById(formationId)
                .orElseThrow(() ->
                        new ModuleNotFoundExceptionForFormation()
                );

        checkAccess(manager, formation);

        return modules
                .findByFormation_IdOrderByPositionAsc(formationId)
                .stream()
                .map(ModuleResponse::from)
                .toList();
    }

    @Transactional
    public ModuleResponse create(
            UUID formationId,
            CreateModuleRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = lockFormation(formationId);

        checkAccess(manager, formation);
        checkEditable(formation);

        List<FormationModule> currentModules =
                modules.findByFormation_IdOrderByPositionAsc(formationId);

        int nextPosition = currentModules.stream()
                .mapToInt(FormationModule::getPosition)
                .max()
                .orElse(0) + 1;

        Instant now = Instant.now();

        FormationModule module = new FormationModule(
                formation,
                request.title().trim(),
                normalizeDescription(request.description()),
                nextPosition,
                now
        );

        modules.saveAndFlush(module);

        return ModuleResponse.from(module);
    }

    @Transactional
    public ModuleResponse update(
            UUID formationId,
            UUID moduleId,
            UpdateModuleRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = lockFormation(formationId);

        checkAccess(manager, formation);
        checkEditable(formation);

        FormationModule module = findModule(formationId, moduleId);

        module.updateInformation(
                request.title().trim(),
                normalizeDescription(request.description()),
                Instant.now()
        );

        modules.flush();

        return ModuleResponse.from(module);
    }

    @Transactional
    public void delete(
            UUID formationId,
            UUID moduleId,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = lockFormation(formationId);

        checkAccess(manager, formation);
        checkEditable(formation);

        FormationModule module = findModule(formationId, moduleId);

        if (videos.existsByModule_Id(moduleId)) {
            throw new ModuleOperationNotAllowedException(
                    "Ce module contient des vidéos. "
                            + "Supprimez ses vidéos avant de supprimer le module."
            );
        }

        List<FormationModule> currentModules =
                modules.findByFormation_IdOrderByPositionAsc(formationId);

        modules.delete(module);

        Instant now = Instant.now();
        int position = 1;

        for (FormationModule current : currentModules) {
            if (!current.getId().equals(moduleId)) {
                current.changePosition(position, now);
                position++;
            }
        }

        modules.flush();
    }

    @Transactional
    public List<ModuleResponse> reorder(
            UUID formationId,
            ReorderModulesRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = lockFormation(formationId);

        checkAccess(manager, formation);
        checkEditable(formation);

        List<FormationModule> currentModules =
                modules.findByFormation_IdOrderByPositionAsc(formationId);

        List<UUID> requestedIds = request.moduleIds();

        Map<UUID, FormationModule> modulesById = new HashMap<>();

        for (FormationModule module : currentModules) {
            modulesById.put(module.getId(), module);
        }

        boolean validOrder =
                requestedIds.size() == currentModules.size()
                        && new HashSet<>(requestedIds).size() == requestedIds.size()
                        && modulesById.keySet().equals(new HashSet<>(requestedIds));

        if (!validOrder) {
            throw new ModuleOperationNotAllowedException(
                    "L'ordre doit contenir exactement tous les modules "
                            + "de cette formation, sans doublon. "
                            + "Actualisez la liste puis réessayez."
            );
        }

        Instant now = Instant.now();

        for (int index = 0; index < requestedIds.size(); index++) {
            FormationModule module = modulesById.get(requestedIds.get(index));

            module.changePosition(index + 1, now);
        }

        modules.flush();

        return requestedIds.stream()
                .map(modulesById::get)
                .map(ModuleResponse::from)
                .toList();
    }

    private UserAccount findManager(String authenticatedEmail) {
        UserAccount account = users
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        boolean active = "ACTIVE".equals(account.getStatus().name());

        boolean authorizedRole =
                "ADMIN".equals(account.getRole().name())
                        || "CONTENT_MANAGER".equals(account.getRole().name());

        if (!active || !authorizedRole) {
            throw new AccessDeniedException("Accès interdit.");
        }

        return account;
    }

    private Formation lockFormation(UUID formationId) {
        return formations.findByIdForUpdate(formationId)
                .orElseThrow(() ->
                        new FormationNotFoundException(formationId)
                );
    }

    private FormationModule findModule(
            UUID formationId,
            UUID moduleId
    ) {
        return modules.findByIdAndFormation_Id(moduleId, formationId)
                .orElseThrow(ModuleNotFoundException::new);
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
            throw new ModuleOperationNotAllowedException(
                    "Les modules d'une formation archivée "
                            + "ne peuvent plus être modifiés."
            );
        }
    }

    private String normalizeDescription(String description) {
        return description == null ? "" : description.trim();
    }

    /*
     * Exception interne pour distinguer une formation inexistante
     * d'un module inexistant.
     */
    @org.springframework.web.bind.annotation.ResponseStatus(
            org.springframework.http.HttpStatus.NOT_FOUND
    )
    private static class ModuleNotFoundExceptionForFormation
            extends RuntimeException {

        private ModuleNotFoundExceptionForFormation() {
            super("Formation introuvable.");
        }
    }
}