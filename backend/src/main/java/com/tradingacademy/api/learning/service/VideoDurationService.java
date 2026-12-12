package com.tradingacademy.api.learning.service;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.formation.repository.ContentAssignmentRepository;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.learning.dto.UpdateVideoDurationRequest;
import com.tradingacademy.api.learning.dto.VideoDurationResponse;
import com.tradingacademy.api.learning.exception.LearningContentNotFoundException;
import com.tradingacademy.api.learning.repository.LearningVideoRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.UUID;

import static org.springframework.http.HttpStatus.CONFLICT;

@Service
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class VideoDurationService {

    private final UserAccountRepository users;
    private final FormationRepository formations;
    private final ContentAssignmentRepository assignments;
    private final LearningVideoRepository videos;
    private final Clock clock;

    public VideoDurationService(
            UserAccountRepository users,
            FormationRepository formations,
            ContentAssignmentRepository assignments,
            LearningVideoRepository videos,
            Clock clock
    ) {
        this.users = users;
        this.formations = formations;
        this.assignments = assignments;
        this.videos = videos;
        this.clock = clock;
    }

    @Transactional
    public VideoDurationResponse updateDuration(
            UUID formationId,
            UUID moduleId,
            UUID videoId,
            UpdateVideoDurationRequest request,
            String email
    ) {
        UserAccount account = users.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès refusé.")
                );

        if (!"ACTIVE".equals(account.getStatus().name())) {
            throw new AccessDeniedException("Accès refusé.");
        }

        Formation formation = formations
                .findByIdForUpdate(formationId)
                .orElseThrow(LearningContentNotFoundException::new);

        boolean admin = "ADMIN".equals(account.getRole().name());

        boolean assignedManager =
                "CONTENT_MANAGER".equals(account.getRole().name())
                        && assignments.existsByUser_IdAndFormation_Id(
                        account.getId(),
                        formationId
                );

        if (!admin && !assignedManager) {
            throw new AccessDeniedException("Accès refusé.");
        }

        if ("ARCHIVED".equals(formation.getStatus().name())) {
            throw new ResponseStatusException(
                    CONFLICT,
                    "Une formation archivée ne peut pas être modifiée."
            );
        }

        ModuleVideo video = videos.findVideoInFormation(
                        formationId,
                        moduleId,
                        videoId
                )
                .orElseThrow(LearningContentNotFoundException::new);

        video.updateDuration(
                request.durationSeconds(),
                clock.instant()
        );

        return new VideoDurationResponse(
                video.getId(),
                video.getDurationSeconds()
        );
    }
}