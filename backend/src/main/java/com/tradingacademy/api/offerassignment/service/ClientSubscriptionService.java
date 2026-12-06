package com.tradingacademy.api.offerassignment.service;

import com.tradingacademy.api.offerassignment.dto.AssignmentFormationResponse;
import com.tradingacademy.api.offerassignment.dto.ClientSubscriptionsResponse;
import com.tradingacademy.api.offerassignment.dto.OfferAssignmentResponse;
import com.tradingacademy.api.offerassignment.dto.SubscriptionSummaryResponse;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.offerassignment.exception.OfferAssignmentNotFoundException;
import com.tradingacademy.api.offerassignment.policy.SubscriptionTrackingPolicy;
import com.tradingacademy.api.offerassignment.repository.ClientOfferAssignmentRepository;
import com.tradingacademy.api.user.dto.UserResponse;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class ClientSubscriptionService {

    private final ClientOfferAssignmentRepository assignments;
    private final UserAccountRepository users;
    private final Clock clock;

    public ClientSubscriptionService(
            ClientOfferAssignmentRepository assignments,
            UserAccountRepository users,
            Clock clock
    ) {
        this.assignments = assignments;
        this.users = users;
        this.clock = clock;
    }

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ClientSubscriptionsResponse getSubscriptions(
            UUID clientId,
            String authenticatedEmail
    ) {
        requireAdmin(authenticatedEmail);

        UserAccount client = users.findById(clientId)
                .orElseThrow(() ->
                        new OfferAssignmentNotFoundException(
                                "Client introuvable."
                        )
                );

        // Un seul instant de référence pour toute la réponse.
        Instant evaluatedAt = clock.instant();

        List<OfferAssignmentResponse> history = assignments
                .findByClient_IdOrderByAssignedAtDescIdDesc(clientId)
                .stream()
                .map(assignment ->
                        OfferAssignmentResponse.from(
                                assignment,
                                evaluatedAt
                        )
                )
                .toList();

        List<AssignmentFormationResponse> formationAccesses =
                history.stream()
                        .flatMap(assignment ->
                                assignment.formations().stream()
                        )
                        .toList();

        SubscriptionSummaryResponse summary =
                new SubscriptionSummaryResponse(
                        history.size(),
                        countOffers(
                                history,
                                OfferAssignmentStatus.PENDING_ACTIVATION
                        ),
                        countOffers(
                                history,
                                OfferAssignmentStatus.ACTIVE
                        ),
                        countOffers(
                                history,
                                OfferAssignmentStatus.EXPIRED
                        ),
                        formationAccesses.size(),
                        countFormationAccesses(
                                formationAccesses,
                                OfferAssignmentStatus.PENDING_ACTIVATION
                        ),
                        countFormationAccesses(
                                formationAccesses,
                                OfferAssignmentStatus.ACTIVE
                        ),
                        countFormationAccesses(
                                formationAccesses,
                                OfferAssignmentStatus.EXPIRED
                        ),
                        formationAccesses.stream()
                                .filter(
                                        AssignmentFormationResponse::expiresSoon
                                )
                                .count()
                );

        return new ClientSubscriptionsResponse(
                UserResponse.from(client),
                evaluatedAt,
                SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS,
                summary,
                history
        );
    }

    private long countOffers(
            List<OfferAssignmentResponse> history,
            OfferAssignmentStatus status
    ) {
        return history.stream()
                .filter(assignment -> assignment.status() == status)
                .count();
    }

    private long countFormationAccesses(
            List<AssignmentFormationResponse> accesses,
            OfferAssignmentStatus status
    ) {
        return accesses.stream()
                .filter(access -> access.status() == status)
                .count();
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
}