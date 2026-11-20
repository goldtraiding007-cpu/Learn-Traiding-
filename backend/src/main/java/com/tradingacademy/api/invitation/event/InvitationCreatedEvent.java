package com.tradingacademy.api.invitation.event;

import java.time.Instant;
import java.util.UUID;

public record InvitationCreatedEvent(
        UUID invitationId,
        String email,
        String firstName,
        String invitationUrl,
        Instant expiresAt
) {
    @Override
    public String toString() {
        return "InvitationCreatedEvent[invitationId="
                + invitationId + "]";
    }
}