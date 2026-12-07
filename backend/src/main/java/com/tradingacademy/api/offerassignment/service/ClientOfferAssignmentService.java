package com.tradingacademy.api.offerassignment.service;

import com.tradingacademy.api.formation.entity.Formation;
import com.tradingacademy.api.offer.entity.CommercialOffer;
import com.tradingacademy.api.offer.entity.CommercialOfferFormation;
import com.tradingacademy.api.offer.repository.CommercialOfferFormationRepository;
import com.tradingacademy.api.offer.repository.CommercialOfferRepository;
import com.tradingacademy.api.offerassignment.dto.AssignOfferRequest;
import com.tradingacademy.api.offerassignment.dto.AssignmentFormationRequest;
import com.tradingacademy.api.offerassignment.dto.OfferAssignmentResponse;
import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignment;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.offerassignment.exception.OfferAssignmentNotFoundException;
import com.tradingacademy.api.offerassignment.exception.OfferAssignmentOperationNotAllowedException;
import com.tradingacademy.api.offerassignment.repository.ClientOfferAssignmentRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class ClientOfferAssignmentService {

    private final ClientOfferAssignmentRepository assignments;
    private final CommercialOfferRepository offers;
    private final CommercialOfferFormationRepository offerFormations;
    private final UserAccountRepository users;
    private final EntityManager entityManager;
    private final Clock clock;

    public ClientOfferAssignmentService(
            ClientOfferAssignmentRepository assignments,
            CommercialOfferRepository offers,
            CommercialOfferFormationRepository offerFormations,
            UserAccountRepository users,
            EntityManager entityManager,
            Clock clock
    ) {
        this.assignments = assignments;
        this.offers = offers;
        this.offerFormations = offerFormations;
        this.users = users;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional
    public OfferAssignmentResponse assign(
            UUID clientId,
            AssignOfferRequest request,
            String authenticatedEmail
    ) {
        UserAccount admin = requireAdmin(authenticatedEmail);

        CommercialOffer offer = offers
                .findByIdForUpdate(request.offerId())
                .orElseThrow(() ->
                        new OfferAssignmentNotFoundException(
                                "Offre commerciale introuvable."
                        )
                );

        List<CommercialOfferFormation> offerItems =
                offerFormations.findByOffer_Id(offer.getId());

        validateRequestedFormations(request, offerItems);

        List<Formation> selectedFormations = offerItems.stream()
                .map(CommercialOfferFormation::getFormation)
                .sorted(
                        Comparator.comparing(
                                formation -> formation.getId().toString()
                        )
                )
                .toList();

        // Rafraîchir sous verrou pour ne pas utiliser un ancien
        // statut chargé avant un archivage concurrent.
        for (Formation formation : selectedFormations) {
            entityManager.refresh(
                    formation,
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (!"PUBLISHED".equals(formation.getStatus().name())) {
                throw operationNotAllowed(
                        "Toutes les formations doivent être publiées. "
                                + "Formation concernée : "
                                + formation.getTitle()
                );
            }
        }

        UserAccount client = users.findByIdForUpdate(clientId)
                .orElseThrow(() ->
                        new OfferAssignmentNotFoundException(
                                "Client introuvable."
                        )
                );

        validateClient(client);

        // Prendre l'instant après l'acquisition du verrou client.
        Instant now = clock.instant();

        boolean alreadyAssigned = assignments
                .findByClient_IdAndSourceOffer_Id(clientId, offer.getId())
                .stream()
                .anyMatch(assignment ->
                        assignment.statusAt(now)
                                != OfferAssignmentStatus.EXPIRED
                );

        if (alreadyAssigned) {
            throw operationNotAllowed(
                    "Cette offre est déjà attribuée au client "
                            + "et reste en attente ou active."
            );
        }

        Map<UUID, Integer> durations = new HashMap<>();

        for (AssignmentFormationRequest item : request.formations()) {
            durations.put(
                    item.formationId(),
                    item.accessDurationMonths()
            );
        }

        ClientOfferAssignment assignment = new ClientOfferAssignment(
                client,
                offer,
                admin,
                now
        );

        for (Formation formation : selectedFormations) {
            assignment.addFormation(
                    formation,
                    durations.get(formation.getId())
            );
        }

        if (client.getFirstLoginAt() != null) {
            assignment.activate(now);
        }

        assignments.saveAndFlush(assignment);

        return OfferAssignmentResponse.from(assignment, now);
    }

    @Transactional(readOnly = true)
    public List<OfferAssignmentResponse> list(
            UUID clientId,
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);
        requireExistingAccount(clientId);

        Instant now = clock.instant();

        return assignments
                .findByClient_IdOrderByAssignedAtDescIdDesc(clientId)
                .stream()
                .map(assignment ->
                        OfferAssignmentResponse.from(assignment, now)
                )
                .toList();
    }

    @Transactional(readOnly = true)
    public OfferAssignmentResponse get(
            UUID clientId,
            UUID assignmentId,
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);
        requireExistingAccount(clientId);

        ClientOfferAssignment assignment = assignments
                .findByIdAndClient_Id(assignmentId, clientId)
                .orElseThrow(() ->
                        new OfferAssignmentNotFoundException(
                                "Attribution introuvable pour ce client."
                        )
                );

        return OfferAssignmentResponse.from(
                assignment,
                clock.instant()
        );
    }

    private void validateRequestedFormations(
            AssignOfferRequest request,
            List<CommercialOfferFormation> offerItems
    ) {
        Set<UUID> offerIds = offerItems.stream()
                .map(item -> item.getFormation().getId())
                .collect(Collectors.toSet());

        Set<UUID> requestedIds = request.formations().stream()
                .map(AssignmentFormationRequest::formationId)
                .collect(Collectors.toSet());

        boolean valid =
                !offerIds.isEmpty()
                        && requestedIds.size() == request.formations().size()
                        && offerIds.equals(requestedIds);

        if (!valid) {
            throw operationNotAllowed(
                    "Les formations doivent correspondre exactement "
                            + "à celles de l'offre, sans doublon. "
                            + "Rechargez l'offre puis réessayez."
            );
        }
    }

    private void validateClient(UserAccount client) {
        if (!"USER".equals(client.getRole().name())) {
            throw operationNotAllowed(
                    "Une offre ne peut être attribuée "
                            + "qu'à un compte de rôle USER."
            );
        }

        String status = client.getStatus().name();

        if (!"INVITED".equals(status) && !"ACTIVE".equals(status)) {
            throw operationNotAllowed(
                    "Une offre ne peut pas être attribuée "
                            + "à un compte désactivé."
            );
        }
    }

    private UserAccount requireAdmin(String authenticatedEmail) {
        UserAccount admin = users
                .findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() ->
                        new AccessDeniedException("Accès interdit.")
                );

        if (
                !"ADMIN".equals(admin.getRole().name())
                        || !"ACTIVE".equals(admin.getStatus().name())
        ) {
            throw new AccessDeniedException("Accès interdit.");
        }

        return admin;
    }

    private void requireExistingAccount(UUID clientId) {
        if (!users.existsById(clientId)) {
            throw new OfferAssignmentNotFoundException(
                    "Client introuvable."
            );
        }
    }

    private OfferAssignmentOperationNotAllowedException
    operationNotAllowed(String message) {
        return new OfferAssignmentOperationNotAllowedException(message);
    }
}