package com.tradingacademy.api.invitation.controller;

import com.tradingacademy.api.invitation.dto.AcceptInvitationRequest;
import com.tradingacademy.api.invitation.service.InvitationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/invitations")
public class InvitationController {

    private final InvitationService invitationService;

    public InvitationController(
            InvitationService invitationService
    ) {
        this.invitationService = invitationService;
    }

    @PostMapping("/accept")
    public Map<String, String> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request
    ) {
        invitationService.acceptInvitation(request);

        return Map.of(
                "message",
                "Votre compte est activé. Vous pouvez vous connecter."
        );
    }
}