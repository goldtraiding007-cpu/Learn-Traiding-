package com.tradingacademy.api.offerassignment.controller;

import com.tradingacademy.api.offerassignment.dto.ClientSubscriptionsResponse;
import com.tradingacademy.api.offerassignment.service.ClientSubscriptionService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users/{clientId}/subscriptions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminClientSubscriptionController {

    private final ClientSubscriptionService service;

    public AdminClientSubscriptionController(
            ClientSubscriptionService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ClientSubscriptionsResponse> getSubscriptions(
            @PathVariable UUID clientId,
            Authentication authentication
    ) {
        ClientSubscriptionsResponse response = service.getSubscriptions(
                clientId,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}