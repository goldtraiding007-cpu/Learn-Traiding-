package com.tradingacademy.api.learning.controller;

import com.tradingacademy.api.learning.dto.NextFormationsResponse;
import com.tradingacademy.api.learning.service.NextFormationService;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/client/formations")
public class ClientNextFormationController {

    private final NextFormationService service;

    public ClientNextFormationController(
            NextFormationService service
    ) {
        this.service = service;
    }

    @GetMapping("/{formationId}/next-formations")
    public ResponseEntity<NextFormationsResponse>
    getNextFormations(
            @PathVariable UUID formationId,
            Authentication authentication
    ) {
        NextFormationsResponse response =
                service.getNextFormations(
                        formationId,
                        authentication.getName()
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}