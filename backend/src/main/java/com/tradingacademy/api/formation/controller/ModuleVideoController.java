package com.tradingacademy.api.formation.controller;

import com.tradingacademy.api.formation.dto.CreateVideoRequest;
import com.tradingacademy.api.formation.dto.ReorderVideosRequest;
import com.tradingacademy.api.formation.dto.UpdateVideoRequest;
import com.tradingacademy.api.formation.dto.VideoResponse;
import com.tradingacademy.api.formation.service.ModuleVideoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(
        "/api/management/formations/{formationId}"
                + "/modules/{moduleId}/videos"
)
@PreAuthorize("hasAnyRole('ADMIN', 'CONTENT_MANAGER')")
public class ModuleVideoController {

    private final ModuleVideoService service;

    public ModuleVideoController(ModuleVideoService service) {
        this.service = service;
    }

    @GetMapping
    public List<VideoResponse> list(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            Authentication authentication
    ) {
        return service.list(
                formationId,
                moduleId,
                authentication.getName()
        );
    }

    @GetMapping("/{videoId}")
    public VideoResponse get(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            Authentication authentication
    ) {
        return service.get(
                formationId,
                moduleId,
                videoId,
                authentication.getName()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VideoResponse create(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @Valid @RequestBody CreateVideoRequest request,
            Authentication authentication
    ) {
        return service.create(
                formationId,
                moduleId,
                request,
                authentication.getName()
        );
    }

    @PutMapping("/{videoId}")
    public VideoResponse update(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            @Valid @RequestBody UpdateVideoRequest request,
            Authentication authentication
    ) {
        return service.update(
                formationId,
                moduleId,
                videoId,
                request,
                authentication.getName()
        );
    }

    @DeleteMapping("/{videoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            Authentication authentication
    ) {
        service.delete(
                formationId,
                moduleId,
                videoId,
                authentication.getName()
        );
    }

    @PutMapping("/order")
    public List<VideoResponse> reorder(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @Valid @RequestBody ReorderVideosRequest request,
            Authentication authentication
    ) {
        return service.reorder(
                formationId,
                moduleId,
                request,
                authentication.getName()
        );
    }
}