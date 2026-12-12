package com.tradingacademy.api.learning.service;

import com.tradingacademy.api.access.entity.FormationCompletion;
import com.tradingacademy.api.access.service.FormationAccessService;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.FormationModule;
import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.formation.repository.FormationModuleRepository;
import com.tradingacademy.api.learning.dto.*;
import com.tradingacademy.api.learning.entity.VideoProgress;
import com.tradingacademy.api.learning.enums.VideoProgressStatus;
import com.tradingacademy.api.learning.repository.ProgressCompletionRepository;
import com.tradingacademy.api.learning.repository.ProgressVideoRepository;
import com.tradingacademy.api.learning.repository.VideoProgressRepository;
import com.tradingacademy.api.access.repository.ClientFormationRightRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('USER')")
@Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
)
public class ClientProgressService {

    private final UserAccountRepository users;
    private final ClientFormationRightRepository rights;
    private final FormationAccessService accessService;
    private final FormationModuleRepository modules;
    private final ProgressVideoRepository videos;
    private final VideoProgressRepository progresses;
    private final ProgressCompletionRepository completions;
    private final Clock clock;

    public ClientProgressService(
            UserAccountRepository users,
            ClientFormationRightRepository rights,
            FormationAccessService accessService,
            FormationModuleRepository modules,
            ProgressVideoRepository videos,
            VideoProgressRepository progresses,
            ProgressCompletionRepository completions,
            Clock clock
    ) {
        this.users = users;
        this.rights = rights;
        this.accessService = accessService;
        this.modules = modules;
        this.videos = videos;
        this.progresses = progresses;
        this.completions = completions;
        this.clock = clock;
    }

    public MyProgressResponse getMyProgress(String email) {
        UserAccount client = findClient(email);
        Instant now = clock.instant();

        Map<UUID, Formation> formationsById =
                new LinkedHashMap<>();

        /*
         * Utilise la méthode du repository de l'US16
         * qui retourne tous les droits du client.
         */
        rights.findByClientId(client.getId())
                .forEach(right -> {
                    Formation formation = right.getFormation();

                    formationsById.putIfAbsent(
                            formation.getId(),
                            formation
                    );
                });

        if (formationsById.isEmpty()) {
            return new MyProgressResponse(now, List.of());
        }

        List<UUID> formationIds =
                new ArrayList<>(formationsById.keySet());

        ProgressData data = loadProgressData(
                client.getId(),
                formationIds
        );

        List<FormationProgressResponse> result =
                formationsById.values()
                        .stream()
                        .sorted(
                                Comparator.comparing(
                                                Formation::getTitle,
                                                String.CASE_INSENSITIVE_ORDER
                                        )
                                        .thenComparing(Formation::getId)
                        )
                        .map(formation -> buildResponse(
                                formation,
                                data,
                                now
                        ))
                        .toList();

        return new MyProgressResponse(now, result);
    }

    public FormationProgressResponse getFormationProgress(
            UUID formationId,
            String email
    ) {
        UserAccount client = findClient(email);

        /*
         * Vérifie que le client possède un droit sur cette
         * formation, même expiré ou encore en attente.
         * Ne pas appeler requireAccessible ici.
         */
        accessService.getMyFormationAccess(
                formationId,
                email
        );

        Formation formation = rights
                .findByClientId(client.getId())
                .stream()
                .map(right -> right.getFormation())
                .filter(item -> item.getId().equals(formationId))
                .findFirst()
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "Cette formation ne vous est pas attribuée."
                        )
                );

        ProgressData data = loadProgressData(
                client.getId(),
                List.of(formationId)
        );

        return buildResponse(
                formation,
                data,
                clock.instant()
        );
    }

    private UserAccount findClient(String email) {
        UserAccount client = users.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès refusé.")
                );

        if (
                !"USER".equals(client.getRole().name())
                        || !"ACTIVE".equals(client.getStatus().name())
        ) {
            throw new AccessDeniedException("Accès refusé.");
        }

        return client;
    }

    private ProgressData loadProgressData(
            UUID userId,
            List<UUID> formationIds
    ) {
        List<ModuleVideo> allVideos =
                videos.findForFormations(formationIds);

        Map<UUID, List<ModuleVideo>> videosByModule =
                allVideos.stream()
                        .collect(Collectors.groupingBy(
                                video -> video.getModule().getId()
                        ));

        Map<UUID, VideoProgress> progressByVideo =
                progresses.findForFormations(
                                userId,
                                formationIds
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                progress -> progress.getVideo().getId(),
                                Function.identity()
                        ));

        Map<UUID, Instant> completedAtByFormation =
                completions.findForFormations(
                                userId,
                                formationIds
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                completion ->
                                        completion.getFormation().getId(),
                                FormationCompletion::getCompletedAt
                        ));

        return new ProgressData(
                videosByModule,
                progressByVideo,
                completedAtByFormation
        );
    }

    private FormationProgressResponse buildResponse(
            Formation formation,
            ProgressData data,
            Instant now
    ) {
        List<FormationModule> formationModules =
                modules.findByFormation_IdOrderByPositionAsc(
                        formation.getId()
                );

        List<ModuleProgressResponse> moduleResponses =
                formationModules.stream()
                        .map(module -> new ModuleProgressResponse(
                                module.getId(),
                                module.getTitle(),
                                module.getPosition(),
                                data.videosByModule()
                                        .getOrDefault(
                                                module.getId(),
                                                List.of()
                                        )
                                        .stream()
                                        .map(video -> toVideoResponse(
                                                video,
                                                data.progressByVideo()
                                                        .get(video.getId())
                                        ))
                                        .toList()
                        ))
                        .toList();

        List<VideoProgressResponse> videoResponses =
                moduleResponses.stream()
                        .flatMap(module -> module.videos().stream())
                        .toList();

        int totalVideos = videoResponses.size();

        int completedVideos = (int) videoResponses.stream()
                .filter(video ->
                        video.status() == VideoProgressStatus.COMPLETED
                )
                .count();

        double percentage = totalVideos == 0
                ? 0
                : roundPercentage(
                completedVideos * 100.0 / totalVideos
        );

        Instant completedAt =
                data.completedAtByFormation()
                        .get(formation.getId());

        boolean started = completedAt != null
                || videoResponses.stream()
                .anyMatch(video ->
                        video.status() != VideoProgressStatus.NOT_STARTED
                );

        return new FormationProgressResponse(
                formation.getId(),
                formation.getTitle(),
                totalVideos,
                completedVideos,
                percentage,
                started,
                completedAt != null,
                completedAt,
                now,
                moduleResponses
        );
    }

    private VideoProgressResponse toVideoResponse(
            ModuleVideo video,
            VideoProgress progress
    ) {
        BigDecimal duration = video.getDurationSeconds();

        boolean durationConfigured =
                duration != null && duration.signum() > 0;

        double maxPosition = progress == null
                ? 0
                : progress.getMaxPositionSeconds().doubleValue();

        Double percentage = null;

        if (durationConfigured) {
            percentage = roundPercentage(
                    Math.min(
                            100,
                            maxPosition * 100
                                    / duration.doubleValue()
                    )
            );
        }

        VideoProgressStatus status;

        if (progress == null) {
            status = VideoProgressStatus.NOT_STARTED;
        } else if (progress.getCompletedAt() != null) {
            status = VideoProgressStatus.COMPLETED;
        } else {
            status = VideoProgressStatus.IN_PROGRESS;
        }

        return new VideoProgressResponse(
                video.getId(),
                video.getTitle(),
                video.getPosition(),
                duration == null ? null : duration.doubleValue(),
                maxPosition,
                percentage,
                durationConfigured,
                status,
                progress == null ? null : progress.getStartedAt(),
                progress == null ? null : progress.getLastWatchedAt(),
                progress == null ? null : progress.getCompletedAt()
        );
    }

    private double roundPercentage(double value) {
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private record ProgressData(
            Map<UUID, List<ModuleVideo>> videosByModule,
            Map<UUID, VideoProgress> progressByVideo,
            Map<UUID, Instant> completedAtByFormation
    ) {
    }
}