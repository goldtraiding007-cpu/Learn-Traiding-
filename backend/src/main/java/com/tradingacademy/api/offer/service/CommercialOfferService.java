package com.tradingacademy.api.offer.service;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.formation.repository.FormationRepository;
import com.tradingacademy.api.offer.dto.*;
import com.tradingacademy.api.offer.entity.CommercialOffer;
import com.tradingacademy.api.offer.entity.CommercialOfferFormation;
import com.tradingacademy.api.offer.exception.OfferNotFoundException;
import com.tradingacademy.api.offer.exception.OfferOperationNotAllowedException;
import com.tradingacademy.api.offer.exception.OfferValidationException;
import com.tradingacademy.api.offer.repository.CommercialOfferFormationRepository;
import com.tradingacademy.api.offer.repository.CommercialOfferRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class CommercialOfferService {

    private final CommercialOfferRepository offers;
    private final CommercialOfferFormationRepository offerFormations;
    private final FormationRepository formations;
    private final UserAccountRepository users;
    private final EntityManager entityManager;

    public CommercialOfferService(
            CommercialOfferRepository offers,
            CommercialOfferFormationRepository offerFormations,
            FormationRepository formations,
            UserAccountRepository users,
            EntityManager entityManager
    ) {
        this.offers = offers;
        this.offerFormations = offerFormations;
        this.formations = formations;
        this.users = users;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<OfferResponse> list(String authenticatedEmail) {
        requireAdmin(authenticatedEmail);

        return offers.findAllByOrderByCreatedAtDescIdDesc()
                .stream()
                .map(offer -> toResponse(
                        offer,
                        offerFormations.findByOffer_Id(offer.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public OfferResponse get(
            UUID offerId,
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);

        CommercialOffer offer = offers.findById(offerId)
                .orElseThrow(OfferNotFoundException::new);

        return toResponse(
                offer,
                offerFormations.findByOffer_Id(offerId)
        );
    }

    @Transactional(readOnly = true)
    public List<OfferFormationOptionResponse> getFormationOptions(
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);

        return formations.findAll().stream()
                .filter(formation ->
                        !"ARCHIVED".equals(formation.getStatus().name())
                )
                .sorted(
                        Comparator.comparing(
                                Formation::getTitle,
                                String.CASE_INSENSITIVE_ORDER
                        ).thenComparing(Formation::getId)
                )
                .map(OfferFormationOptionResponse::from)
                .toList();
    }

    @Transactional
    public OfferResponse create(
            CreateOfferRequest request,
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);

        validateCoaching(
                request.coachingIncluded(),
                request.coachingSessions(),
                request.coachingDescription()
        );

        Map<UUID, Formation> selectedFormations =
                lockAndValidateFormations(
                        request.formations(),
                        Set.of()
                );

        Instant now = Instant.now();

        CommercialOffer offer = new CommercialOffer(
                request.name().trim(),
                normalizeText(request.description()),
                normalizePrice(request.price()),
                request.coachingIncluded(),
                request.coachingSessions(),
                normalizeText(request.coachingDescription()),
                now
        );

        offers.save(offer);

        List<CommercialOfferFormation> links = new ArrayList<>();

        for (OfferFormationRequest item : request.formations()) {
            CommercialOfferFormation link =
                    new CommercialOfferFormation(
                            offer,
                            selectedFormations.get(item.formationId()),
                            item.accessDurationMonths()
                    );

            links.add(offerFormations.save(link));
        }

        offerFormations.flush();

        return toResponse(offer, links);
    }

    @Transactional
    public OfferResponse update(
            UUID offerId,
            UpdateOfferRequest request,
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);

        validateCoaching(
                request.coachingIncluded(),
                request.coachingSessions(),
                request.coachingDescription()
        );

        CommercialOffer offer = offers.findByIdForUpdate(offerId)
                .orElseThrow(OfferNotFoundException::new);

        List<CommercialOfferFormation> existing =
                offerFormations.findByOffer_Id(offerId);

        Map<UUID, CommercialOfferFormation> existingByFormation =
                new HashMap<>();

        for (CommercialOfferFormation link : existing) {
            existingByFormation.put(
                    link.getFormation().getId(),
                    link
            );
        }

        Map<UUID, Formation> selectedFormations =
                lockAndValidateFormations(
                        request.formations(),
                        existingByFormation.keySet()
                );

        Set<UUID> requestedIds = selectedFormations.keySet();

        List<CommercialOfferFormation> removed = existing.stream()
                .filter(link ->
                        !requestedIds.contains(
                                link.getFormation().getId()
                        )
                )
                .toList();

        offerFormations.deleteAll(removed);

        List<CommercialOfferFormation> finalLinks = new ArrayList<>();

        for (OfferFormationRequest item : request.formations()) {
            CommercialOfferFormation link =
                    existingByFormation.get(item.formationId());

            if (link == null) {
                link = new CommercialOfferFormation(
                        offer,
                        selectedFormations.get(item.formationId()),
                        item.accessDurationMonths()
                );

                offerFormations.save(link);
            } else {
                link.updateAccessDurationMonths(
                        item.accessDurationMonths()
                );
            }

            finalLinks.add(link);
        }

        offer.updateInformation(
                request.name().trim(),
                normalizeText(request.description()),
                normalizePrice(request.price()),
                request.coachingIncluded(),
                request.coachingSessions(),
                normalizeText(request.coachingDescription()),
                Instant.now()
        );

        offerFormations.flush();
        offers.flush();

        return toResponse(offer, finalLinks);
    }

    private Map<UUID, Formation> lockAndValidateFormations(
            List<OfferFormationRequest> requested,
            Set<UUID> alreadyIncluded
    ) {
        if (requested == null || requested.isEmpty()) {
            throw new OfferValidationException(
                    "formations",
                    "Sélectionnez au moins une formation."
            );
        }

        Set<UUID> uniqueIds = new HashSet<>();

        for (OfferFormationRequest item : requested) {
            if (!uniqueIds.add(item.formationId())) {
                throw new OfferValidationException(
                        "formations",
                        "Une formation ne peut apparaître "
                                + "qu'une seule fois dans l'offre."
                );
            }
        }

        List<UUID> sortedIds = uniqueIds.stream()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();

        Map<UUID, Formation> selected = new HashMap<>();

        for (UUID formationId : sortedIds) {
            Formation formation = formations
                    .findByIdForUpdate(formationId)
                    .orElseThrow(() ->
                            new OfferOperationNotAllowedException(
                                    "Une formation sélectionnée "
                                            + "n'existe plus. Actualisez les choix."
                            )
                    );

            entityManager.refresh(
                    formation,
                    LockModeType.PESSIMISTIC_WRITE
            );

            boolean archived =
                    "ARCHIVED".equals(formation.getStatus().name());

            if (archived && !alreadyIncluded.contains(formationId)) {
                throw new OfferOperationNotAllowedException(
                        "Une formation archivée ne peut pas être ajoutée : "
                                + formation.getTitle()
                );
            }

            selected.put(formationId, formation);
        }

        return selected;
    }

    private void validateCoaching(
            boolean included,
            int sessions,
            String description
    ) {
        String normalizedDescription = normalizeText(description);

        if (included) {
            if (sessions < 1 || sessions > 1000) {
                throw new OfferValidationException(
                        "coachingSessions",
                        "Le coaching doit contenir entre 1 et 1000 séances."
                );
            }

            if (normalizedDescription.isBlank()) {
                throw new OfferValidationException(
                        "coachingDescription",
                        "La description du coaching est obligatoire."
                );
            }

            return;
        }

        if (sessions != 0) {
            throw new OfferValidationException(
                    "coachingSessions",
                    "Le nombre de séances doit être 0 "
                            + "lorsque le coaching n'est pas inclus."
            );
        }

        if (!normalizedDescription.isEmpty()) {
            throw new OfferValidationException(
                    "coachingDescription",
                    "La description du coaching doit être vide "
                            + "lorsque le coaching n'est pas inclus."
            );
        }
    }

    private OfferResponse toResponse(
            CommercialOffer offer,
            List<CommercialOfferFormation> links
    ) {
        List<OfferFormationResponse> includedFormations = links.stream()
                .sorted(
                        Comparator.comparing(
                                (CommercialOfferFormation link) ->
                                        link.getFormation().getTitle(),
                                String.CASE_INSENSITIVE_ORDER
                        ).thenComparing(
                                link -> link.getFormation().getId()
                        )
                )
                .map(OfferFormationResponse::from)
                .toList();

        return new OfferResponse(
                offer.getId(),
                offer.getName(),
                offer.getDescription(),
                offer.getPrice(),
                offer.getCurrency(),
                offer.isCoachingIncluded(),
                offer.getCoachingSessions(),
                offer.getCoachingDescription(),
                includedFormations,
                offer.getCreatedAt(),
                offer.getUpdatedAt()
        );
    }

    private void requireAdmin(String authenticatedEmail) {
        UserAccount account = users
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        boolean active =
                "ACTIVE".equals(account.getStatus().name());

        boolean admin =
                "ADMIN".equals(account.getRole().name());

        if (!active || !admin) {
            throw new AccessDeniedException("Accès interdit.");
        }
    }

    private BigDecimal normalizePrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.UNNECESSARY);
    }

    private String normalizeText(String text) {
        return text == null ? "" : text.trim();
    }
}