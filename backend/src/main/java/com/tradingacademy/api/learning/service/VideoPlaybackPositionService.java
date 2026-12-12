package com.tradingacademy.api.learning.service;

import com.tradingacademy.api.access.dto.FormationAccessResponse;
import com.tradingacademy.api.access.service.FormationAccessService;
import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.learning.dto.PlaybackPositionResponse;
import com.tradingacademy.api.learning.dto.SavePlaybackPositionRequest;
import com.tradingacademy.api.learning.entity.VideoPlaybackPosition;
import com.tradingacademy.api.learning.exception.InvalidPlaybackPositionException;
import com.tradingacademy.api.learning.exception.LearningContentNotFoundException;
import com.tradingacademy.api.learning.exception.PlaybackPositionConflictException;
import com.tradingacademy.api.learning.repository.LearningVideoRepository;
import com.tradingacademy.api.learning.repository.VideoPlaybackPositionRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

@Service
@PreAuthorize("hasRole('USER')")
public class VideoPlaybackPositionService {

    private final VideoPlaybackPositionRepository positions;
    private final LearningVideoRepository videos;
    private final UserAccountRepository users;
    private final FormationAccessService formationAccess;
    private final EntityManager entityManager;
    private final Clock clock;
    private final VideoProgressService videoProgressService;

    public VideoPlaybackPositionService(
            VideoPlaybackPositionRepository positions,
            LearningVideoRepository videos,
            UserAccountRepository users,
            FormationAccessService formationAccess,
            EntityManager entityManager,
            Clock clock,
            VideoProgressService videoProgressService
    ) {
        this.positions = positions;
        this.videos = videos;
        this.users = users;
        this.formationAccess = formationAccess;
        this.entityManager = entityManager;
        this.clock = clock;
        this.videoProgressService = videoProgressService;
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public PlaybackPositionResponse getPosition(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            String authenticatedEmail
    ) {
        UserAccount client = findClient(authenticatedEmail);

        checkAccessibleVideo(
                formationId,
                moduleId,
                videoId,
                authenticatedEmail
        );

        return positions
                .findByUser_IdAndVideo_Id(client.getId(), videoId)
                .map(position ->
                        PlaybackPositionResponse.from(
                                formationId,
                                moduleId,
                                videoId,
                                position
                        )
                )
                .orElseGet(() ->
                        PlaybackPositionResponse.empty(
                                formationId,
                                moduleId,
                                videoId
                        )
                );
    }

    @Transactional
    public PlaybackPositionResponse savePosition(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            SavePlaybackPositionRequest request,
            String authenticatedEmail
    ) {
        BigDecimal normalizedPosition =
                normalizePosition(request.positionSeconds());

        UserAccount found = findClient(authenticatedEmail);

        UserAccount client = users
                .findByIdForUpdate(found.getId())
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        // Le compte peut avoir été chargé avant le verrou.
        entityManager.refresh(
                client,
                LockModeType.PESSIMISTIC_WRITE
        );

        validateClient(client);

        ModuleVideo video = checkAccessibleVideo(
                formationId,
                moduleId,
                videoId,
                authenticatedEmail
        );

        VideoPlaybackPosition position = positions
                .findByUser_IdAndVideo_Id(client.getId(), videoId)
                .orElse(null);

        if (position == null) {
            if (request.version() != null) {
                throw new PlaybackPositionConflictException();
            }

            position = new VideoPlaybackPosition(
                    client,
                    video,
                    normalizedPosition,
                    clock.instant()
            );

            positions.save(position);
        } else {
            if (
                    request.version() == null
                            || !Objects.equals(
                            position.getVersion(),
                            request.version()
                    )
            ) {
                throw new PlaybackPositionConflictException();
            }

            position.updatePosition(
                    normalizedPosition,
                    clock.instant()
            );
        }

        // Récupérer la version générée ou incrémentée avant la réponse.
        positions.flush();

        // 4. Mise à jour de la progression dans la même transaction.
        videoProgressService.recordPosition(
                client,
                video,
                normalizedPosition,
                clock.instant()
        );

        return PlaybackPositionResponse.from(
                formationId,
                moduleId,
                videoId,
                position
        );
    }

    private ModuleVideo checkAccessibleVideo(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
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

        return videos.findVideoInFormation(
                formationId,
                moduleId,
                videoId
        ).orElseThrow(LearningContentNotFoundException::new);
    }

    private UserAccount findClient(String authenticatedEmail) {
        UserAccount account = users
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        validateClient(account);

        return account;
    }

    private void validateClient(UserAccount account) {
        if (
                !"ACTIVE".equals(account.getStatus().name())
                        || !"USER".equals(account.getRole().name())
        ) {
            throw new AccessDeniedException("Accès interdit.");
        }
    }

    private BigDecimal normalizePosition(Double value) {
        if (
                value == null
                        || !Double.isFinite(value)
                        || value < 0
                        || value > 604800
        ) {
            throw new InvalidPlaybackPositionException();
        }

        return BigDecimal.valueOf(value)
                .setScale(3, RoundingMode.HALF_UP);
    }
}