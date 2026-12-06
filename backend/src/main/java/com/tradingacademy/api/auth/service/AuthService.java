package com.tradingacademy.api.auth.service;

import com.tradingacademy.api.auth.dto.AuthenticatedUserResponse;
import com.tradingacademy.api.offerassignment.service.OfferAssignmentActivationService;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final OfferAssignmentActivationService offerActivation;

    public AuthService(
            UserAccountRepository userAccountRepository,
            OfferAssignmentActivationService offerActivation
    ) {
        this.userAccountRepository = userAccountRepository;
        this.offerActivation = offerActivation;
    }

    @Transactional
    public AuthenticatedUserResponse recordSuccessfulLogin(
            String email,
            long authenticatedVersion
    ) {
        UserAccount existing = findActiveAccount(email);

        UserAccount user = userAccountRepository
                .findByIdForUpdate(existing.getId())
                .orElseThrow(this::invalidCredentials);

        if (user.getStatus() != AccountStatus.ACTIVE
                || user.getCredentialsVersion() != authenticatedVersion) {
            throw invalidCredentials();
        }

        if (user.getFirstLoginAt() == null) {
            user.setFirstLoginAt(Instant.now());
        }

        Instant now = Instant.now();

        if (user.getFirstLoginAt() == null) {
            user.setFirstLoginAt(now);
        }

        if ("USER".equals(user.getRole().name())) {
            offerActivation.activatePending(
                    user.getId(),
                    now
            );
        }

        return AuthenticatedUserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public AuthenticatedUserResponse getCurrentUser(String email) {
        return AuthenticatedUserResponse.from(
                findActiveAccount(email)
        );
    }

    private UserAccount findActiveAccount(String email) {
        UserAccount user = userAccountRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(this::invalidCredentials);

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw invalidCredentials();
        }

        return user;
    }

    private BadCredentialsException invalidCredentials() {
        return new BadCredentialsException(
                "E-mail ou mot de passe incorrect."
        );
    }
}