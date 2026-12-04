package com.tradingacademy.api.formation.controller;

import com.tradingacademy.api.formation.dto.AssignContentManagerRequest;
import com.tradingacademy.api.formation.dto.ContentAssignmentResponse;
import com.tradingacademy.api.formation.dto.ContentManagerOptionResponse;
import com.tradingacademy.api.formation.service.ContentAssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminContentAssignmentController {

    private final ContentAssignmentService service;

    public AdminContentAssignmentController(
            ContentAssignmentService service
    ) {
        this.service = service;
    }

    @GetMapping("/content-managers")
    public List<ContentManagerOptionResponse> getContentManagers() {
        return service.getAssignableContentManagers();
    }

    @GetMapping("/formations/{formationId}/assignments")
    public List<ContentAssignmentResponse> getAssignments(
            @PathVariable("formationId") UUID formationId
    ) {
        return service.getAssignments(formationId);
    }

    @PostMapping("/formations/{formationId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public ContentAssignmentResponse assign(
            @PathVariable("formationId") UUID formationId,
            @Valid @RequestBody AssignContentManagerRequest request
    ) {
        return service.assignContentManager(
                formationId,
                request
        );
    }

    @DeleteMapping(
            "/formations/{formationId}/assignments/{userId}"
    )
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @PathVariable("formationId") UUID formationId,
            @PathVariable("userId") UUID userId
    ) {
        service.removeAssignment(
                formationId,
                userId
        );
    }
}