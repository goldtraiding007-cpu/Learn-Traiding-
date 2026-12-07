package com.tradingacademy.api.offerassignment.controller;

import com.tradingacademy.api.offerassignment.dto.MySubscriptionsResponse;
import com.tradingacademy.api.offerassignment.service.MySubscriptionService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/subscriptions")
@PreAuthorize("hasRole('USER')")
public class ClientSubscriptionController {

    private final MySubscriptionService service;

    public ClientSubscriptionController(
            MySubscriptionService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<MySubscriptionsResponse> getMySubscriptions(
            Authentication authentication
    ) {
        MySubscriptionsResponse response =
                service.getMySubscriptions(
                        authentication.getName()
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}