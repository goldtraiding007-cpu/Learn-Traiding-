package com.tradingacademy.api.learning.controller;

import com.tradingacademy.api.learning.dto.UpdateVideoDurationRequest;
import com.tradingacademy.api.learning.dto.VideoDurationResponse;
import com.tradingacademy.api.learning.service.VideoDurationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(
        "/api/management/formations/{formationId}" +
                "/modules/{moduleId}/videos/{videoId}/duration"
)
public class ManagementVideoDurationController {

    private final VideoDurationService service;

    public ManagementVideoDurationController(
            VideoDurationService service
    ) {
        this.service = service;
    }

    @PutMapping
    public ResponseEntity<VideoDurationResponse> updateDuration(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            @Valid @RequestBody UpdateVideoDurationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.updateDuration(
                        formationId,
                        moduleId,
                        videoId,
                        request,
                        authentication.getName()
                ));
    }
}