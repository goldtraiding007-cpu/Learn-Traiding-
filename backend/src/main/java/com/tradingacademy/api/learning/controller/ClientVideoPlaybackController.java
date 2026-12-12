package com.tradingacademy.api.learning.controller;

import com.tradingacademy.api.learning.dto.PlaybackPositionResponse;
import com.tradingacademy.api.learning.dto.SavePlaybackPositionRequest;
import com.tradingacademy.api.learning.service.VideoPlaybackPositionService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(
        "/api/client/formations/{formationId}"
                + "/modules/{moduleId}/videos/{videoId}/playback-position"
)
@PreAuthorize("hasRole('USER')")
public class ClientVideoPlaybackController {

    private final VideoPlaybackPositionService service;

    public ClientVideoPlaybackController(
            VideoPlaybackPositionService service
    ) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<PlaybackPositionResponse> getPosition(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            Authentication authentication
    ) {
        PlaybackPositionResponse response = service.getPosition(
                formationId,
                moduleId,
                videoId,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PutMapping
    public ResponseEntity<PlaybackPositionResponse> savePosition(
            @PathVariable UUID formationId,
            @PathVariable UUID moduleId,
            @PathVariable UUID videoId,
            @Valid @RequestBody SavePlaybackPositionRequest request,
            Authentication authentication
    ) {
        PlaybackPositionResponse response = service.savePosition(
                formationId,
                moduleId,
                videoId,
                request,
                authentication.getName()
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}