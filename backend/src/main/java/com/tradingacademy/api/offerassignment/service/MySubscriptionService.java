package com.tradingacademy.api.offerassignment.service;

import com.tradingacademy.api.offerassignment.dto.MyFormationAccessResponse;
import com.tradingacademy.api.offerassignment.dto.MyOfferSubscriptionResponse;
import com.tradingacademy.api.offerassignment.dto.MySubscriptionsResponse;
import com.tradingacademy.api.offerassignment.dto.SubscriptionSummaryResponse;
import com.tradingacademy.api.offerassignment.enums.OfferAssignmentStatus;
import com.tradingacademy.api.offerassignment.policy.SubscriptionTrackingPolicy;
import com.tradingacademy.api.offerassignment.repository.ClientOfferAssignmentRepository;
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

@Service
@PreAuthorize("hasRole('USER')")
public class MySubscriptionService {

    private final ClientOfferAssignmentRepository assignments;
    private final UserAccountRepository users;
    private final Clock clock;

    public MySubscriptionService(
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
    public MySubscriptionsResponse getMySubscriptions(
            String authenticatedEmail
    ) {
        UserAccount client = requireActiveClient(authenticatedEmail);

        Instant evaluatedAt = clock.instant();

        List<MyOfferSubscriptionResponse> subscriptions =
                assignments
                        .findByClient_IdOrderByAssignedAtDescIdDesc(
                                client.getId()
                        )
                        .stream()
                        .map(assignment ->
                                MyOfferSubscriptionResponse.from(
                                        assignment,
                                        evaluatedAt
                                )
                        )
                        .toList();

        List<MyFormationAccessResponse> formationAccesses =
                subscriptions.stream()
                        .flatMap(subscription ->
                                subscription.formations().stream()
                        )
                        .toList();

        SubscriptionSummaryResponse summary =
                new SubscriptionSummaryResponse(
                        subscriptions.size(),
                        countSubscriptions(
                                subscriptions,
                                OfferAssignmentStatus.PENDING_ACTIVATION
                        ),
                        countSubscriptions(
                                subscriptions,
                                OfferAssignmentStatus.ACTIVE
                        ),
                        countSubscriptions(
                                subscriptions,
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
                                        MyFormationAccessResponse::expiresSoon
                                )
                                .count()
                );

        return new MySubscriptionsResponse(
                evaluatedAt,
                SubscriptionTrackingPolicy.EXPIRING_SOON_DAYS,
                summary,
                subscriptions
        );
    }

    private UserAccount requireActiveClient(String authenticatedEmail) {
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

    private long countSubscriptions(
            List<MyOfferSubscriptionResponse> subscriptions,
            OfferAssignmentStatus status
    ) {
        return subscriptions.stream()
                .filter(subscription ->
                        subscription.status() == status
                )
                .count();
    }

    private long countFormationAccesses(
            List<MyFormationAccessResponse> accesses,
            OfferAssignmentStatus status
    ) {
        return accesses.stream()
                .filter(access -> access.status() == status)
                .count();
    }
}