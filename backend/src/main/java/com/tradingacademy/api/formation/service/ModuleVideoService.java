package com.tradingacademy.api.formation.service;

import com.tradingacademy.api.formation.dto.CreateVideoRequest;
import com.tradingacademy.api.formation.dto.ReorderVideosRequest;
import com.tradingacademy.api.formation.dto.UpdateVideoRequest;
import com.tradingacademy.api.formation.dto.VideoResponse;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.FormationModule;
import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.formation.exception.ModuleNotFoundException;
import com.tradingacademy.api.formation.exception.VideoNotFoundException;
import com.tradingacademy.api.formation.exception.VideoOperationNotAllowedException;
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
public class ModuleVideoService {

    private final FormationRepository formations;
    private final FormationModuleRepository modules;
    private final ModuleVideoRepository videos;
    private final ContentAssignmentRepository assignments;
    private final UserAccountRepository users;

    public ModuleVideoService(
            FormationRepository formations,
            FormationModuleRepository modules,
            ModuleVideoRepository videos,
            ContentAssignmentRepository assignments,
            UserAccountRepository users
    ) {
        this.formations = formations;
        this.modules = modules;
        this.videos = videos;
        this.assignments = assignments;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<VideoResponse> list(
            UUID formationId,
            UUID moduleId,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = findFormation(formationId, false);

        checkAccess(manager, formation);
        findModule(formationId, moduleId);

        return videos.findByModule_IdOrderByPositionAsc(moduleId)
                .stream()
                .map(VideoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VideoResponse get(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = findFormation(formationId, false);

        checkAccess(manager, formation);
        findModule(formationId, moduleId);

        return VideoResponse.from(findVideo(moduleId, videoId));
    }

    @Transactional
    public VideoResponse create(
            UUID formationId,
            UUID moduleId,
            CreateVideoRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = findFormation(formationId, true);

        checkAccess(manager, formation);
        checkEditable(formation);

        FormationModule module = findModule(formationId, moduleId);

        List<ModuleVideo> currentVideos =
                videos.findByModule_IdOrderByPositionAsc(moduleId);

        int nextPosition = currentVideos.stream()
                .mapToInt(ModuleVideo::getPosition)
                .max()
                .orElse(0) + 1;

        Instant now = Instant.now();

        ModuleVideo video = new ModuleVideo(
                module,
                request.title().trim(),
                request.videoUrl().trim(),
                normalizeText(request.associatedText()),
                nextPosition,
                now
        );

        video.updateDuration(
                request.durationSeconds(),
                now
        );

        videos.saveAndFlush(video);

        return VideoResponse.from(video);
    }

    @Transactional
    public VideoResponse update(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            UpdateVideoRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = findFormation(formationId, true);

        checkAccess(manager, formation);
        checkEditable(formation);
        findModule(formationId, moduleId);

        ModuleVideo video = findVideo(moduleId, videoId);

        Instant now = Instant.now();

        video.updateInformation(
                request.title().trim(),
                request.videoUrl().trim(),
                normalizeText(request.associatedText()),
                Instant.now()
        );

        video.updateDuration(
                request.durationSeconds(),
                now
        );

        videos.flush();

        return VideoResponse.from(video);
    }

    @Transactional
    public void delete(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = findFormation(formationId, true);

        checkAccess(manager, formation);
        checkEditable(formation);
        findModule(formationId, moduleId);

        ModuleVideo video = findVideo(moduleId, videoId);

        List<ModuleVideo> currentVideos =
                videos.findByModule_IdOrderByPositionAsc(moduleId);

        videos.delete(video);

        Instant now = Instant.now();
        int position = 1;

        for (ModuleVideo current : currentVideos) {
            if (!current.getId().equals(videoId)) {
                current.changePosition(position, now);
                position++;
            }
        }

        videos.flush();
    }

    @Transactional
    public List<VideoResponse> reorder(
            UUID formationId,
            UUID moduleId,
            ReorderVideosRequest request,
            String authenticatedEmail
    ) {
        UserAccount manager = findManager(authenticatedEmail);

        Formation formation = findFormation(formationId, true);

        checkAccess(manager, formation);
        checkEditable(formation);
        findModule(formationId, moduleId);

        List<ModuleVideo> currentVideos =
                videos.findByModule_IdOrderByPositionAsc(moduleId);

        List<UUID> requestedIds = request.videoIds();

        Map<UUID, ModuleVideo> videosById = new HashMap<>();

        for (ModuleVideo video : currentVideos) {
            videosById.put(video.getId(), video);
        }

        boolean validOrder =
                requestedIds.size() == currentVideos.size()
                        && new HashSet<>(requestedIds).size() == requestedIds.size()
                        && videosById.keySet().equals(new HashSet<>(requestedIds));

        if (!validOrder) {
            throw new VideoOperationNotAllowedException(
                    "L'ordre doit contenir exactement toutes les vidéos "
                            + "de ce module, sans doublon. "
                            + "Actualisez la liste puis réessayez."
            );
        }

        Instant now = Instant.now();

        for (int index = 0; index < requestedIds.size(); index++) {
            ModuleVideo video = videosById.get(requestedIds.get(index));

            video.changePosition(index + 1, now);
        }

        videos.flush();

        return requestedIds.stream()
                .map(videosById::get)
                .map(VideoResponse::from)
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

    private Formation findFormation(
            UUID formationId,
            boolean forUpdate
    ) {
        return (
                forUpdate
                        ? formations.findByIdForUpdate(formationId)
                        : formations.findById(formationId)
        ).orElseThrow(() ->
                new VideoNotFoundException("Formation introuvable.")
        );
    }

    private FormationModule findModule(
            UUID formationId,
            UUID moduleId
    ) {
        return modules.findByIdAndFormation_Id(moduleId, formationId)
                .orElseThrow(ModuleNotFoundException::new);
    }

    private ModuleVideo findVideo(
            UUID moduleId,
            UUID videoId
    ) {
        return videos.findByIdAndModule_Id(videoId, moduleId)
                .orElseThrow(() ->
                        new VideoNotFoundException(
                                "Vidéo introuvable dans ce module."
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
            throw new VideoOperationNotAllowedException(
                    "Les vidéos d'une formation archivée "
                            + "ne peuvent plus être modifiées."
            );
        }
    }

    private String normalizeText(String text) {
        // Les retours à la ligne et les espaces du texte sont conservés.
        return text == null ? "" : text;
    }
}