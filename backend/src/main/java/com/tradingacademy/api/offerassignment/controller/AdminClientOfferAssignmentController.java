package com.tradingacademy.api.offerassignment.controller;

import com.tradingacademy.api.offerassignment.dto.AssignOfferRequest;
import com.tradingacademy.api.offerassignment.dto.OfferAssignmentResponse;
import com.tradingacademy.api.offerassignment.service.ClientOfferAssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users/{clientId}/offer-assignments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminClientOfferAssignmentController {

    private final ClientOfferAssignmentService service;

    public AdminClientOfferAssignmentController(
            ClientOfferAssignmentService service
    ) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferAssignmentResponse assign(
            @PathVariable UUID clientId,
            @Valid @RequestBody AssignOfferRequest request,
            Authentication authentication
    ) {
        return service.assign(
                clientId,
                request,
                authentication.getName()
        );
    }

    @GetMapping
    public List<OfferAssignmentResponse> list(
            @PathVariable UUID clientId,
            Authentication authentication
    ) {
        return service.list(
                clientId,
                authentication.getName()
        );
    }

    @GetMapping("/{assignmentId}")
    public OfferAssignmentResponse get(
            @PathVariable UUID clientId,
            @PathVariable UUID assignmentId,
            Authentication authentication
    ) {
        return service.get(
                clientId,
                assignmentId,
                authentication.getName()
        );
    }
}