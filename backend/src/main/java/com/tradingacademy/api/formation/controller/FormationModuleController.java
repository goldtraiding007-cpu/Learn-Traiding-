package com.tradingacademy.api.formation.controller;

import com.tradingacademy.api.formation.dto.CreateModuleRequest;
import com.tradingacademy.api.formation.dto.ModuleResponse;
import com.tradingacademy.api.formation.dto.ReorderModulesRequest;
import com.tradingacademy.api.formation.dto.UpdateModuleRequest;
import com.tradingacademy.api.formation.service.FormationModuleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/management/formations/{formationId}/modules")
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class FormationModuleController {

    private final FormationModuleService service;

    public FormationModuleController(FormationModuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<ModuleResponse> list(
            @PathVariable UUID formationId,
            Authentication authentication
    ) {
        return service.list(
                formationId,
                authentication.getName()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleResponse create(
            @PathVariable UUID formationId,
            @Valid @RequestBody CreateModuleRequest request,
            Authentication authentication
    ) {
        return service.create(
                formationId,
                request,
                authentication.getName()
        );
    }

    @PutMapping("/{moduleId}")
    public ModuleResponse update(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @Valid @RequestBody UpdateModuleRequest request,
            Authentication authentication
    ) {
        return service.update(
                formationId,
                moduleId,
                request,
                authentication.getName()
        );
    }

    @DeleteMapping("/{moduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            Authentication authentication
    ) {
        service.delete(
                formationId,
                moduleId,
                authentication.getName()
        );
    }

    @PutMapping("/order")
    public List<ModuleResponse> reorder(
            @PathVariable UUID formationId,
            @Valid @RequestBody ReorderModulesRequest request,
            Authentication authentication
    ) {
        return service.reorder(
                formationId,
                request,
                authentication.getName()
        );
    }
}