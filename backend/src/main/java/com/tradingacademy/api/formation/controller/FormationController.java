package com.tradingacademy.api.formation.controller;

import com.tradingacademy.api.formation.dto.CreateFormationRequest;
import com.tradingacademy.api.formation.dto.FormationResponse;
import com.tradingacademy.api.formation.dto.UpdateFormationRequest;
import com.tradingacademy.api.formation.service.FormationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/management/formations")
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class FormationController {

    private final FormationService service;

    public FormationController(FormationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FormationResponse create(
            @Valid @RequestBody CreateFormationRequest request,
            Authentication authentication
    ) {
        return service.createFormation(
                request,
                authentication.getName()
        );
    }

    @GetMapping
    public List<FormationResponse> list(
            Authentication authentication
    ) {
        return service.getManageableFormations(
                authentication.getName()
        );
    }

    @GetMapping("/{id}")
    public FormationResponse getById(
            @PathVariable("id") UUID id,
            Authentication authentication
    ) {
        return service.getFormationById(
                id,
                authentication.getName()
        );
    }

    @PutMapping("/{id}")
    public FormationResponse update(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateFormationRequest request,
            Authentication authentication
    ) {
        return service.updateFormation(
                id,
                request,
                authentication.getName()
        );
    }

    @PatchMapping("/{id}/publish")
    public FormationResponse publish(
            @PathVariable("id") UUID id,
            Authentication authentication
    ) {
        return service.publishFormation(
                id,
                authentication.getName()
        );
    }

    @PatchMapping("/{id}/archive")
    public FormationResponse archive(
            @PathVariable("id") UUID id,
            Authentication authentication
    ) {
        return service.archiveFormation(
                id,
                authentication.getName()
        );
    }
}