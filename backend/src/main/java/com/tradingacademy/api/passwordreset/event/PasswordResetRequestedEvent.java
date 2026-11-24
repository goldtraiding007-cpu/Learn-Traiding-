package com.tradingacademy.api.passwordreset.event;

import java.time.Instant;
import java.util.UUID;

public record PasswordResetRequestedEvent(
        UUID tokenId,
        String email,
        String firstName,
        String resetUrl,
        Instant expiresAt
) {
    @Override
    public String toString() {
        return "PasswordResetRequestedEvent[tokenId=" + tokenId + "]";
    }
}