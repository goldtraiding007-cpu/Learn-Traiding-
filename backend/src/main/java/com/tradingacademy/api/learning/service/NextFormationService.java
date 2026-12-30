package com.tradingacademy.api.learning.service;

import com.tradingacademy.api.access.service.FormationAccessService;
import com.tradingacademy.api.formation.repository.FormationPrerequisiteRepository;
import com.tradingacademy.api.learning.dto.FormationProgressResponse;
import com.tradingacademy.api.learning.dto.NextFormationResponse;
import com.tradingacademy.api.learning.dto.NextFormationsResponse;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('USER')")
@Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
)
public class NextFormationService {

    private final ClientProgressService progressService;
    private final FormationAccessService accessService;
    private final FormationPrerequisiteRepository prerequisites;
    private final Clock clock;

    public NextFormationService(
            ClientProgressService progressService,
            FormationAccessService accessService,
            FormationPrerequisiteRepository prerequisites,
            Clock clock
    ) {
        this.progressService = progressService;
        this.accessService = accessService;
        this.prerequisites = prerequisites;
        this.clock = clock;
    }

    public NextFormationsResponse getNextFormations(
            UUID formationId,
            String email
    ) {
        /*
         * Vérifie également que la formation actuelle
         * appartient aux droits du client.
         *
         * La consultation reste possible si son droit
         * a expiré, conformément à l'US19.
         */
        FormationProgressResponse currentProgress =
                progressService.getFormationProgress(
                        formationId,
                        email
                );

        /*
         * Formations qui dépendent directement
         * de la formation actuelle.
         */
        Set<UUID> dependentFormationIds =
                prerequisites
                        .findByPrerequisiteFormation_Id(formationId)
                        .stream()
                        .map(prerequisite ->
                                prerequisite.getFormation().getId()
                        )
                        .collect(Collectors.toSet());

        if (dependentFormationIds.isEmpty()) {
            return new NextFormationsResponse(
                    formationId,
                    currentProgress.completed(),
                    currentProgress.completedAt(),
                    clock.instant(),
                    List.of()
            );
        }

        /*
         * L'US16 retourne uniquement les formations
         * attribuées au client et calcule leurs accès.
         *
         * On n'expose donc pas les formations
         * auxquelles le client ne possède aucun droit.
         */
        var myFormations = accessService.listMyFormations(email);

        List<NextFormationResponse> nextFormations =
                myFormations.formations()
                        .stream()
                        .filter(formation ->
                                dependentFormationIds.contains(
                                        formation.id()
                                )
                        )
                        .map(formation ->
                                new NextFormationResponse(
                                        formation.id(),
                                        formation.title(),
                                        formation.level(),
                                        formation.access()
                                )
                        )
                        .sorted(
                                Comparator
                                        .comparingInt(
                                                (NextFormationResponse item) ->
                                                        item.level().getRank()
                                        )
                                        .thenComparing(
                                                NextFormationResponse::title,
                                                String.CASE_INSENSITIVE_ORDER
                                        )
                                        .thenComparing(
                                                NextFormationResponse::formationId
                                        )
                        )
                        .toList();

        return new NextFormationsResponse(
                formationId,
                currentProgress.completed(),
                currentProgress.completedAt(),
                myFormations.evaluatedAt(),
                nextFormations
        );
    }
}