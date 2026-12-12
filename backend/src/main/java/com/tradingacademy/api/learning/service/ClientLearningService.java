package com.tradingacademy.api.learning.service;

import com.tradingacademy.api.access.dto.FormationAccessResponse;
import com.tradingacademy.api.access.exception.ClientFormationNotFoundException;
import com.tradingacademy.api.access.service.FormationAccessService;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.FormationModule;
import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.formation.repository.FormationModuleRepository;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.learning.dto.FormationContentResponse;
import com.tradingacademy.api.learning.dto.LearningModuleResponse;
import com.tradingacademy.api.learning.dto.LearningVideoResponse;
import com.tradingacademy.api.learning.dto.LearningVideoSummaryResponse;
import com.tradingacademy.api.learning.exception.LearningContentNotFoundException;
import com.tradingacademy.api.learning.repository.LearningVideoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@PreAuthorize("hasRole('USER')")
public class ClientLearningService {

    private final FormationAccessService formationAccess;
    private final FormationRepository formations;
    private final FormationModuleRepository modules;
    private final LearningVideoRepository videos;

    public ClientLearningService(
            FormationAccessService formationAccess,
            FormationRepository formations,
            FormationModuleRepository modules,
            LearningVideoRepository videos
    ) {
        this.formationAccess = formationAccess;
        this.formations = formations;
        this.modules = modules;
        this.videos = videos;
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public FormationContentResponse getFormationContent(
            UUID formationId,
            String authenticatedEmail
    ) {
        FormationAccessResponse access = requireAccessible(
                formationId,
                authenticatedEmail
        );

        Formation formation = formations.findById(formationId)
                .orElseThrow(ClientFormationNotFoundException::new);

        List<FormationModule> orderedModules =
                modules.findByFormation_IdOrderByPositionAsc(formationId);

        List<LearningVideoRepository.VideoNavigationRow> navigation =
                videos.findNavigationByFormationId(formationId);

        Map<UUID, List<LearningVideoSummaryResponse>> videosByModule =
                new HashMap<>();

        for (LearningVideoRepository.VideoNavigationRow video : navigation) {
            videosByModule.computeIfAbsent(
                    video.getModuleId(),
                    ignored -> new ArrayList<>()
            ).add(video.toResponse());
        }

        List<LearningModuleResponse> moduleResponses =
                orderedModules.stream()
                        .map(module ->
                                new LearningModuleResponse(
                                        module.getId(),
                                        module.getTitle(),
                                        module.getDescription(),
                                        module.getPosition(),
                                        List.copyOf(
                                                videosByModule.getOrDefault(
                                                        module.getId(),
                                                        List.of()
                                                )
                                        )
                                )
                        )
                        .toList();

        return new FormationContentResponse(
                formation.getId(),
                formation.getTitle(),
                formation.getDescription(),
                formation.getLevel(),
                access.evaluatedAt(),
                access.expiresAt(),
                moduleResponses
        );
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public LearningVideoResponse getVideo(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            String authenticatedEmail
    ) {
        FormationAccessResponse access = requireAccessible(
                formationId,
                authenticatedEmail
        );

        ModuleVideo video = videos.findVideoInFormation(
                formationId,
                moduleId,
                videoId
        ).orElseThrow(LearningContentNotFoundException::new);

        return new LearningVideoResponse(
                video.getId(),
                formationId,
                moduleId,
                video.getTitle(),
                video.getPosition(),
                video.getVideoUrl(),
                video.getAssociatedText(),
                access.evaluatedAt(),
                access.expiresAt()
        );
    }

    /*
     * Utiliser le même calcul qu'US16.
     * On conserve la réponse pour transmettre l'instant
     * d'évaluation et l'expiration au frontend.
     */
    private FormationAccessResponse requireAccessible(
            UUID formationId,
            String authenticatedEmail
    ) {
        FormationAccessResponse access =
                formationAccess.getMyFormationAccess(
                        formationId,
                        authenticatedEmail
                );

        if (!access.accessible()) {
            throw new AccessDeniedException(access.reason());
        }

        return access;
    }
}