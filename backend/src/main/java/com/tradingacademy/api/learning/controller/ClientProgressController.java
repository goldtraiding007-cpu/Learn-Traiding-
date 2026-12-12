package com.tradingacademy.api.learning.controller;

import com.tradingacademy.api.learning.dto.FormationProgressResponse;
import com.tradingacademy.api.learning.dto.MyProgressResponse;
import com.tradingacademy.api.learning.service.ClientProgressService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/client")
public class ClientProgressController {

    private final ClientProgressService service;

    public ClientProgressController(
            ClientProgressService service
    ) {
        this.service = service;
    }

    @GetMapping("/progress")
    public ResponseEntity<MyProgressResponse> getMyProgress(
            Authentication authentication
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.getMyProgress(
                        authentication.getName()
                ));
    }

    @GetMapping("/formations/{formationId}/progress")
    public ResponseEntity<FormationProgressResponse>
    getFormationProgress(
            @PathVariable UUID formationId,
            Authentication authentication
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.getFormationProgress(
                        formationId,
                        authentication.getName()
                ));
    }
}