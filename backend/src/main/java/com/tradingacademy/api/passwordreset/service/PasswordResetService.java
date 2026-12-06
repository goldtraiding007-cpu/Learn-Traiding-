package com.tradingacademy.api.passwordreset.service;

import com.tradingacademy.api.exception.InvalidPasswordException;
import com.tradingacademy.api.passwordreset.exception.InvalidPasswordResetTokenException;
import com.tradingacademy.api.passwordreset.dto.ResetPasswordRequest;
import com.tradingacademy.api.passwordreset.entity.PasswordResetToken;
import com.tradingacademy.api.passwordreset.event.PasswordResetRequestedEvent;
import com.tradingacademy.api.passwordreset.repository.PasswordResetTokenRepository;
import com.tradingacademy.api.user.entity.UserAccount;
import com.tradingacademy.api.user.enums.AccountStatus;
import com.tradingacademy.api.user.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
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
import java.util.Locale;
import java.util.UUID;

@Service
public class PasswordResetService {

    private final UserAccountRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    private final SecureRandom random = new SecureRandom();

    private final String frontendUrl;
    private final long validityMinutes;

    public PasswordResetService(
            UserAccountRepository users,
            PasswordResetTokenRepository tokens,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher events,

            @Value("${app.frontend-url:http://localhost:4200}")
            String frontendUrl,

            @Value("${app.password-reset.validity-minutes:30}")
            long validityMinutes
    ) {
        if (validityMinutes <= 0) {
            throw new IllegalArgumentException(
                    "La durée de validité doit être positive."
            );
        }

        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.frontendUrl = frontendUrl;
        this.validityMinutes = validityMinutes;
    }

    @Transactional
    public void requestReset(String email) {
        String normalizedEmail = email.strip()
                .toLowerCase(Locale.ROOT);

        var existing = users.findByEmailIgnoreCase(normalizedEmail);

        if (existing.isEmpty()) {
            return;
        }

        UserAccount user = users
                .findByIdForUpdate(existing.get().getId())
                .orElse(null);

        if (user == null || user.getStatus() != AccountStatus.ACTIVE) {
            return;
        }

        Instant now = Instant.now();

        tokens.revokeUnused(user.getId(), now);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        Instant expiresAt = now.plus(
                Duration.ofMinutes(validityMinutes)
        );

        PasswordResetToken resetToken = new PasswordResetToken(
                user,
                hash(token),
                now,
                expiresAt
        );

        tokens.saveAndFlush(resetToken);

        String url = UriComponentsBuilder
                .fromUriString(frontendUrl)
                .pathSegment("reset-password")
                .queryParam("token", token)
                .build()
                .toUriString();

        events.publishEvent(
                new PasswordResetRequestedEvent(
                        resetToken.getId(),
                        user.getEmail(),
                        user.getFirstName(),
                        url,
                        expiresAt
                )
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = hash(request.token());

        // Lecture initiale pour connaître le compte.
        UUID userId = tokens.findUserIdByTokenHash(tokenHash)
                .orElseThrow(InvalidPasswordResetTokenException::new);

        // Même ordre de verrouillage que requestReset :
        // compte, puis jeton.
        UserAccount user = users.findByIdForUpdate(userId)
                .orElseThrow(InvalidPasswordResetTokenException::new);

        PasswordResetToken token = tokens
                .findByHashForUpdate(tokenHash)
                .orElseThrow(InvalidPasswordResetTokenException::new);

        validateToken(token, user, Instant.now());
        validatePassword(request);

        String encoded = passwordEncoder.encode(request.password());

        Instant acceptedAt = Instant.now();

        validateToken(token, user, acceptedAt);

        user.setPasswordHash(encoded);
        user.incrementCredentialsVersion();

        token.markUsed(acceptedAt);

        // Flush le jeton utilisé avant de révoquer les autres.
        tokens.flush();
        tokens.revokeUnused(userId, acceptedAt);

        // Statut, rôle et firstLoginAt ne changent pas.
    }

    private void validateToken(
            PasswordResetToken token,
            UserAccount user,
            Instant now
    ) {
        if (user.getStatus() != AccountStatus.ACTIVE
                || !token.getUser().getId().equals(user.getId())
                || token.getUsedAt() != null
                || token.getRevokedAt() != null
                || !token.getExpiresAt().isAfter(now)) {
            throw new InvalidPasswordResetTokenException();
        }
    }

    private void validatePassword(ResetPasswordRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new InvalidPasswordException(
                    "Les mots de passe ne correspondent pas."
            );
        }

        if (request.password().isBlank()
                || request.password().length() < 12) {
            throw new InvalidPasswordException(
                    "Le mot de passe doit contenir au moins 12 caractères."
            );
        }

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidPasswordException(
                    "Le mot de passe ne doit pas dépasser 72 octets UTF-8."
            );
        }
    }

    public static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 indisponible.",
                    exception
            );
        }
    }
}