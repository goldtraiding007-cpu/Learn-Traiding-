package com.tradingacademy.api.access.service;

import com.tradingacademy.api.access.dto.*;
import com.tradingacademy.api.access.enums.FormationAccessStatus;
import com.tradingacademy.api.access.exception.ClientFormationNotFoundException;
import com.tradingacademy.api.access.repository.ClientFormationRightRepository;
import com.tradingacademy.api.access.repository.FormationCompletionRepository;
import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.entity.FormationPrerequisite;
import com.tradingacademy.api.formation.repository.FormationPrerequisiteRepository;
import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignmentFormation;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.offerassignment.policy.SubscriptionTrackingPolicy;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('USER')")
public class FormationAccessService {

    private final UserAccountRepository users;
    private final ClientFormationRightRepository rights;
    private final FormationPrerequisiteRepository prerequisites;
    private final FormationCompletionRepository completions;
    private final Clock clock;

    public FormationAccessService(
            UserAccountRepository users,
            ClientFormationRightRepository rights,
            FormationPrerequisiteRepository prerequisites,
            FormationCompletionRepository completions,
            Clock clock
    ) {
        this.users = users;
        this.rights = rights;
        this.prerequisites = prerequisites;
        this.completions = completions;
        this.clock = clock;
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public MyFormationsResponse listMyFormations(
            String authenticatedEmail
    ) {
        UserAccount client = requireClient(authenticatedEmail);
        Instant evaluatedAt = clock.instant();

        List<ClientOfferAssignmentFormation> clientRights =
                rights.findByClientId(client.getId());

        if (clientRights.isEmpty()) {
            return new MyFormationsResponse(
                    evaluatedAt,
                    SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS,
                    List.of()
            );
        }

        Map<UUID, List<ClientOfferAssignmentFormation>> byFormation =
                clientRights.stream()
                        .collect(Collectors.groupingBy(
                                right -> right.getFormation().getId()
                        ));

        PrerequisiteContext context = loadPrerequisiteContext(
                client.getId(),
                byFormation.keySet(),
                evaluatedAt
        );

        List<MyFormationResponse> result = byFormation.values().stream()
                .map(formationRights -> {
                    Formation formation =
                            formationRights.get(0).getFormation();

                    FormationAccessResponse access = evaluate(
                            formation,
                            formationRights,
                            context,
                            evaluatedAt
                    );

                    return new MyFormationResponse(
                            formation.getId(),
                            formation.getTitle(),
                            formation.getDescription(),
                            formation.getLevel(),
                            access
                    );
                })
                .sorted(
                        Comparator.comparingInt(
                                (MyFormationResponse formation) ->
                                        formation.level().getRank()
                        ).thenComparing(
                                MyFormationResponse::title,
                                String.CASE_INSENSITIVE_ORDER
                        ).thenComparing(
                                formation -> formation.id().toString()
                        )
                )
                .toList();

        return new MyFormationsResponse(
                evaluatedAt,
                SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS,
                result
        );
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public FormationAccessResponse getMyFormationAccess(
            UUID formationId,
            String authenticatedEmail
    ) {
        UserAccount client = requireClient(authenticatedEmail);
        Instant evaluatedAt = clock.instant();

        List<ClientOfferAssignmentFormation> formationRights =
                rights.findForClientAndFormation(
                        client.getId(),
                        formationId
                );

        if (formationRights.isEmpty()) {
            throw new ClientFormationNotFoundException();
        }

        Formation formation = formationRights.get(0).getFormation();

        PrerequisiteContext context = loadPrerequisiteContext(
                client.getId(),
                Set.of(formationId),
                evaluatedAt
        );

        return evaluate(
                formation,
                formationRights,
                context,
                evaluatedAt
        );
    }

    /*
     * À réutiliser depuis les futurs services de consultation
     * des modules et vidéos côté client.
     */
    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public void requireAccessible(
            UUID formationId,
            String authenticatedEmail
    ) {
        FormationAccessResponse access = getMyFormationAccess(
                formationId,
                authenticatedEmail
        );

        if (!access.accessible()) {
            throw new AccessDeniedException(access.reason());
        }
    }

    private FormationAccessResponse evaluate(
            Formation formation,
            List<ClientOfferAssignmentFormation> formationRights,
            PrerequisiteContext context,
            Instant evaluatedAt
    ) {
        List<ClientOfferAssignmentFormation> activeRights =
                formationRights.stream()
                        .filter(right -> right.isActiveAt(evaluatedAt))
                        .toList();

        if (activeRights.isEmpty()) {
            boolean pending = formationRights.stream()
                    .anyMatch(right ->
                            right.statusAt(evaluatedAt)
                                    == OfferAssignmentStatus.PENDING_ACTIVATION
                    );

            if (pending) {
                return response(
                        formation.getId(),
                        evaluatedAt,
                        OfferAssignmentStatus.PENDING_ACTIVATION,
                        FormationAccessStatus.PENDING_ACTIVATION,
                        "Vos droits sont en attente d'activation.",
                        null,
                        false,
                        List.of()
                );
            }

            Instant lastExpiration = formationRights.stream()
                    .map(ClientOfferAssignmentFormation::getExpiresAt)
                    .filter(Objects::nonNull)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            return response(
                    formation.getId(),
                    evaluatedAt,
                    OfferAssignmentStatus.EXPIRED,
                    FormationAccessStatus.EXPIRED,
                    "Tous vos droits d'accès à cette formation sont expirés.",
                    lastExpiration,
                    false,
                    List.of()
            );
        }

        Instant expiration = activeRights.stream()
                .map(ClientOfferAssignmentFormation::getExpiresAt)
                .max(Comparator.naturalOrder())
                .orElseThrow();

        Instant threshold = evaluatedAt.plus(
                SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS,
                ChronoUnit.DAYS
        );

        boolean expiresSoon = !expiration.isAfter(threshold);

        if (!"PUBLISHED".equals(formation.getStatus().name())) {
            return response(
                    formation.getId(),
                    evaluatedAt,
                    OfferAssignmentStatus.ACTIVE,
                    FormationAccessStatus.UNAVAILABLE,
                    "Cette formation est actuellement indisponible.",
                    expiration,
                    expiresSoon,
                    List.of()
            );
        }

        List<MissingPrerequisiteResponse> missing =
                context.byFormation()
                        .getOrDefault(formation.getId(), List.of())
                        .stream()
                        .filter(prerequisite ->
                                !context.completedIds().contains(
                                        prerequisite.getId()
                                )
                        )
                        .map(MissingPrerequisiteResponse::from)
                        .sorted(
                                Comparator.comparing(
                                        MissingPrerequisiteResponse::title,
                                        String.CASE_INSENSITIVE_ORDER
                                ).thenComparing(
                                        prerequisite ->
                                                prerequisite.id().toString()
                                )
                        )
                        .toList();

        if (!missing.isEmpty()) {
            String titles = missing.stream()
                    .map(MissingPrerequisiteResponse::title)
                    .collect(Collectors.joining(", "));

            return response(
                    formation.getId(),
                    evaluatedAt,
                    OfferAssignmentStatus.ACTIVE,
                    FormationAccessStatus.LOCKED,
                    "Terminez les formations prérequises : " + titles + ".",
                    expiration,
                    expiresSoon,
                    missing
            );
        }

        return response(
                formation.getId(),
                evaluatedAt,
                OfferAssignmentStatus.ACTIVE,
                FormationAccessStatus.ACCESSIBLE,
                "Vous pouvez accéder à cette formation.",
                expiration,
                expiresSoon,
                List.of()
        );
    }

    private PrerequisiteContext loadPrerequisiteContext(
            UUID clientId,
            Collection<UUID> formationIds,
            Instant evaluatedAt
    ) {
        if (formationIds.isEmpty()) {
            return new PrerequisiteContext(Map.of(), Set.of());
        }

        List<FormationPrerequisite> links =
                prerequisites.findByFormation_IdIn(formationIds);

        Map<UUID, List<Formation>> byFormation = new HashMap<>();

        for (FormationPrerequisite link : links) {
            byFormation.computeIfAbsent(
                    link.getFormation().getId(),
                    ignored -> new ArrayList<>()
            ).add(link.getPrerequisiteFormation());
        }

        Set<UUID> prerequisiteIds = links.stream()
                .map(link -> link.getPrerequisiteFormation().getId())
                .collect(Collectors.toSet());

        Set<UUID> completedIds = prerequisiteIds.isEmpty()
                ? Set.of()
                : completions.findCompletedFormationIds(
                clientId,
                prerequisiteIds,
                evaluatedAt
        );

        return new PrerequisiteContext(
                byFormation,
                completedIds
        );
    }

    private FormationAccessResponse response(
            UUID formationId,
            Instant evaluatedAt,
            OfferAssignmentStatus rightStatus,
            FormationAccessStatus status,
            String reason,
            Instant expiresAt,
            boolean expiresSoon,
            List<MissingPrerequisiteResponse> missingPrerequisites
    ) {
        return new FormationAccessResponse(
                formationId,
                evaluatedAt,
                rightStatus,
                status,
                status == FormationAccessStatus.ACCESSIBLE,
                reason,
                expiresAt,
                expiresSoon,
                missingPrerequisites
        );
    }

    private UserAccount requireClient(String authenticatedEmail) {
        UserAccount account = users
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        boolean active =
                "ACTIVE".equals(account.getStatus().name());

        boolean client =
                "USER".equals(account.getRole().name());

        if (!active || !client) {
            throw new AccessDeniedException("Accès interdit.");
        }

        return account;
    }

    private record PrerequisiteContext(
            Map<UUID, List<Formation>> byFormation,
            Set<UUID> completedIds
    ) {
    }
}