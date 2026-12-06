package com.tradingacademy.api.invitation.service;

import com.tradingacademy.api.invitation.exception.InvalidInvitationException;
import com.tradingacademy.api.exception.InvalidPasswordException;
import com.tradingacademy.api.invitation.dto.AcceptInvitationRequest;
import com.tradingacademy.api.invitation.entity.AccountInvitation;
import com.tradingacademy.api.invitation.event.InvitationCreatedEvent;
import com.tradingacademy.api.invitation.repository.AccountInvitationRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class InvitationService {

    private final AccountInvitationRepository invitationRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    private final SecureRandom secureRandom = new SecureRandom();

    private final String frontendUrl;
    private final long validityHours;

    public InvitationService(
            AccountInvitationRepository invitationRepository,
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher,

            @Value("${app.frontend-url:http://localhost:4200}")
            String frontendUrl,

            @Value("${app.invitation.validity-hours:24}")
            long validityHours
    ) {
        if (validityHours <= 0) {
            throw new IllegalArgumentException(
                    "La durée de validité doit être positive."
            );
        }

        this.invitationRepository = invitationRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.frontendUrl = frontendUrl;
        this.validityHours = validityHours;
    }

    // Cette méthode doit être appelée dans la transaction
    // qui crée le compte.
    @Transactional(propagation = Propagation.MANDATORY)
    public void createInvitation(UserAccount user) {
        if (user.getStatus() != AccountStatus.INVITED) {
            throw new IllegalStateException(
                    "Une invitation nécessite un compte invité."
            );
        }

        String token = generateToken();

        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofHours(validityHours));

        AccountInvitation invitation = new AccountInvitation(
                user,
                hashToken(token),
                now,
                expiresAt
        );

        invitationRepository.saveAndFlush(invitation);

        String invitationUrl = UriComponentsBuilder
                .fromUriString(frontendUrl)
                .pathSegment("accept-invitation")
                .queryParam("token", token)
                .build()
                .toUriString();

        eventPublisher.publishEvent(
                new InvitationCreatedEvent(
                        invitation.getId(),
                        user.getEmail(),
                        user.getFirstName(),
                        invitationUrl,
                        expiresAt
                )
        );
    }

    @Transactional
    public void acceptInvitation(AcceptInvitationRequest request) {
        AccountInvitation invitation = invitationRepository
                .findByTokenHashForUpdate(hashToken(request.token()))
                .orElseThrow(InvalidInvitationException::new);

        UserAccount user = userAccountRepository
                .findByIdForUpdate(invitation.getUser().getId())
                .orElseThrow(InvalidInvitationException::new);

        Instant now = Instant.now();

        if (invitation.getUsedAt() != null
                || !invitation.getExpiresAt().isAfter(now)
                || user.getStatus() != AccountStatus.INVITED) {
            throw new InvalidInvitationException();
        }

        validatePassword(
                request.password(),
                request.confirmPassword()
        );

        String passwordHash = passwordEncoder.encode(
                request.password()
        );

        // Vérification après le hachage, qui peut prendre du temps.
        Instant acceptedAt = Instant.now();

        if (!invitation.getExpiresAt().isAfter(acceptedAt)) {
            throw new InvalidInvitationException();
        }

        user.setPasswordHash(passwordHash);
        user.setStatus(AccountStatus.ACTIVE);

        invitation.markUsed(acceptedAt);

        // Les entités sont suivies par JPA :
        // leurs changements seront enregistrés au commit.
        // firstLoginAt reste inchangé.
    }

    private void validatePassword(
            String password,
            String confirmPassword
    ) {
        if (!password.equals(confirmPassword)) {
            throw new InvalidPasswordException(
                    "Les mots de passe ne correspondent pas."
            );
        }

        if (password.isBlank() || password.length() < 12) {
            throw new InvalidPasswordException(
                    "Le mot de passe doit contenir au moins 12 caractères."
            );
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidPasswordException(
                    "Le mot de passe ne doit pas dépasser 72 octets UTF-8."
            );
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 indisponible.",
                    exception
            );
        }
    }
}