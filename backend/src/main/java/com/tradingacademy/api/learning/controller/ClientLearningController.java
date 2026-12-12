package com.tradingacademy.api.learning.controller;

import com.tradingacademy.api.learning.dto.FormationContentResponse;
import com.tradingacademy.api.learning.dto.LearningVideoResponse;
import com.tradingacademy.api.learning.service.ClientLearningService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/client/formations")
@PreAuthorize("hasRole('USER')")
public class ClientLearningController {

    private final ClientLearningService service;

    public ClientLearningController(
            ClientLearningService service
    ) {
        this.service = service;
    }

    @GetMapping("/{formationId}/content")
    public ResponseEntity<FormationContentResponse> getFormationContent(
            @PathVariable UUID formationId,
            Authentication authentication
    ) {
        FormationContentResponse response =
                service.getFormationContent(
                        formationId,
                        authentication.getName()
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @GetMapping(
            "/{formationId}/modules/{moduleId}/videos/{videoId}"
    )
    public ResponseEntity<LearningVideoResponse> getVideo(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            Authentication authentication
    ) {
        LearningVideoResponse response = service.getVideo(
                formationId,
                moduleId,
                videoId,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}