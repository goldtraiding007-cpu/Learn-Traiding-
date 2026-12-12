package com.tradingacademy.api.learning.service;

import com.tradingacademy.api.formation.entity.ModuleVideo;
import com.tradingacademy.api.learning.entity.VideoProgress;
import com.tradingacademy.api.learning.repository.ProgressCompletionRepository;
import com.tradingacademy.api.learning.repository.ProgressVideoRepository;
import com.tradingacademy.api.learning.repository.VideoProgressRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class VideoProgressService {

    private final VideoProgressRepository progresses;
    private final ProgressVideoRepository videos;
    private final ProgressCompletionRepository completions;

    public VideoProgressService(
            VideoProgressRepository progresses,
            ProgressVideoRepository videos,
            ProgressCompletionRepository completions
    ) {
        this.progresses = progresses;
        this.videos = videos;
        this.completions = completions;
    }

    /*
     * Le service appelant doit :
     * - avoir vérifié les droits ;
     * - avoir verrouillé le compte client ;
     * - avoir validé la version de la position de reprise.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordPosition(
            UserAccount client,
            ModuleVideo video,
            BigDecimal position,
            Instant now
    ) {
        // Charger le lecteur sans avancer ne commence pas une vidéo.
        if (position.signum() <= 0) {
            return;
        }

        BigDecimal duration = video.getDurationSeconds();

        BigDecimal boundedPosition = duration == null
                ? position
                : position.min(duration);

        VideoProgress progress = progresses
                .findByUser_IdAndVideo_Id(
                        client.getId(),
                        video.getId()
                )
                .orElseGet(() -> progresses.save(
                        new VideoProgress(client, video, now)
                ));

        progress.recordPosition(
                boundedPosition,
                duration,
                now
        );

        progresses.flush();

        recordFormationCompletionIfNecessary(
                client.getId(),
                video.getModule().getFormation().getId(),
                now
        );
    }

    private void recordFormationCompletionIfNecessary(
            UUID userId,
            UUID formationId,
            Instant now
    ) {
        List<ModuleVideo> formationVideos =
                videos.findForFormations(List.of(formationId));

        if (formationVideos.isEmpty()) {
            return;
        }

        Map<UUID, VideoProgress> progressByVideo =
                progresses.findForFormations(
                                userId,
                                List.of(formationId)
                        )
                        .stream()
                        .collect(Collectors.toMap(
                                progress -> progress.getVideo().getId(),
                                Function.identity()
                        ));

        boolean allCompleted = formationVideos.stream()
                .allMatch(video -> {
                    VideoProgress progress =
                            progressByVideo.get(video.getId());

                    return progress != null
                            && progress.getCompletedAt() != null;
                });

        if (allCompleted) {
            completions.insertIfAbsent(
                    UUID.randomUUID(),
                    userId,
                    formationId,
                    now
            );
        }
    }
}