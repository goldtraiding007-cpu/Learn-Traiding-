package com.tradingacademy.api.formation.controller;

import com.tradingacademy.api.formation.dto.FormationRequirementsResponse;
import com.tradingacademy.api.formation.dto.PrerequisiteOptionResponse;
import com.tradingacademy.api.formation.dto.UpdateFormationRequirementsRequest;
import com.tradingacademy.api.formation.enums.FormationLevel;
import com.tradingacademy.api.formation.service.FormationRequirementsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/management/formations/{formationId}")
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class FormationRequirementsController {

    private final FormationRequirementsService service;

    public FormationRequirementsController(
            FormationRequirementsService service
    ) {
        this.service = service;
    }

    @GetMapping("/requirements")
    public FormationRequirementsResponse get(
            @PathVariable UUID formationId,
            Authentication authentication
    ) {
        return service.get(
                formationId,
                authentication.getName()
        );
    }

    @GetMapping("/prerequisite-options")
    public List<PrerequisiteOptionResponse> getOptions(
            @PathVariable UUID formationId,
            @RequestParam FormationLevel level,
            Authentication authentication
    ) {
        return service.getOptions(
                formationId,
                level,
                authentication.getName()
        );
    }

    @PutMapping("/requirements")
    public FormationRequirementsResponse update(
            @PathVariable UUID formationId,
            @Valid @RequestBody UpdateFormationRequirementsRequest request,
            Authentication authentication
    ) {
        return service.update(
                formationId,
                request,
                authentication.getName()
        );
    }
}