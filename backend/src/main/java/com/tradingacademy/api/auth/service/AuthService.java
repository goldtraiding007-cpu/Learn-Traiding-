package com.tradingacademy.api.auth.service;

import com.tradingacademy.api.auth.dto.AuthenticatedUserResponse;
import com.tradingacademy.api.offerassignment.service.OfferAssignmentActivationService;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final OfferAssignmentActivationService offerActivation;
    private final EntityManager entityManager;
    private final Clock clock;

    public AuthService(
            UserAccountRepository users,
            OfferAssignmentActivationService offerActivation,
            EntityManager entityManager,
            Clock clock
    ) {
        this.users = users;
        this.offerActivation = offerActivation;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    /*
     * Appelée uniquement après authentification réussie
     * par AuthenticationManager.
     */
    @Transactional
    public AuthenticatedUserResponse recordSuccessfulLogin(
            String email,
            long authenticatedCredentialsVersion
    ) {
        UserAccount found = users.findByEmailIgnoreCase(email)
                .orElseThrow(this::authenticationRejected);

        UserAccount account = users.findByIdForUpdate(found.getId())
                .orElseThrow(this::authenticationRejected);

        /*
         * Le compte a déjà pu être chargé avant l'acquisition du verrou.
         * Rafraîchir pour vérifier les valeurs actuelles en base.
         */
        entityManager.refresh(
                account,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (!"ACTIVE".equals(account.getStatus().name())) {
            throw authenticationRejected();
        }

        if (
                account.getCredentialsVersion()
                        != authenticatedCredentialsVersion
        ) {
            throw authenticationRejected();
        }

        if (account.getFirstLoginAt() == null) {
            Instant firstLoginTime = clock.instant();

            account.setFirstLoginAt(firstLoginTime);

            if ("USER".equals(account.getRole().name())) {
                offerActivation.activatePending(
                        account.getId(),
                        firstLoginTime
                );
            }
        }

        users.flush();

        return toResponse(account);
    }

    /*
     * Consultation du profil :
     * ne déclenche aucune activation.
     */
    @Transactional(readOnly = true)
    public AuthenticatedUserResponse getCurrentUser(String email) {
        UserAccount account = users.findByEmailIgnoreCase(email)
                .orElseThrow(this::authenticationRejected);

        if (!"ACTIVE".equals(account.getStatus().name())) {
            throw authenticationRejected();
        }

        return toResponse(account);
    }

    private AuthenticatedUserResponse toResponse(UserAccount account) {
        return new AuthenticatedUserResponse(
                account.getId(),
                account.getFirstName(),
                account.getLastName(),
                account.getEmail(),
                account.getRole()
        );
    }

    private BadCredentialsException authenticationRejected() {
        return new BadCredentialsException(
                "Authentification refusée."
        );
    }
}