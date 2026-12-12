package com.tradingacademy.api.access.controller;

import com.tradingacademy.api.access.dto.FormationAccessResponse;
import com.tradingacademy.api.access.dto.MyFormationsResponse;
import com.tradingacademy.api.access.service.FormationAccessService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/client/formations")
@PreAuthorize("hasRole('USER')")
public class ClientFormationController {

    private final FormationAccessService service;

    public ClientFormationController(
            FormationAccessService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<MyFormationsResponse> listMyFormations(
            Authentication authentication
    ) {
        MyFormationsResponse response = service.listMyFormations(
                authentication.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @GetMapping("/{formationId}/access")
    public ResponseEntity<FormationAccessResponse> getAccess(
            @PathVariable UUID formationId,
            Authentication authentication
    ) {
        FormationAccessResponse response =
                service.getMyFormationAccess(
                        formationId,
                        authentication.getName()
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}