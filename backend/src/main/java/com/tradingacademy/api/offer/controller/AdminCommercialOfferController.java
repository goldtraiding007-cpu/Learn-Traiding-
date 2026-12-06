package com.tradingacademy.api.offer.controller;

import com.tradingacademy.api.offer.dto.CreateOfferRequest;
import com.tradingacademy.api.offer.dto.OfferFormationOptionResponse;
import com.tradingacademy.api.offer.dto.OfferResponse;
import com.tradingacademy.api.offer.dto.UpdateOfferRequest;
import com.tradingacademy.api.offer.service.CommercialOfferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/offers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCommercialOfferController {

    private final CommercialOfferService service;

    public AdminCommercialOfferController(
            CommercialOfferService service
    ) {
        this.service = service;
    }

    @GetMapping
    public List<OfferResponse> list(
            Authentication authentication
    ) {
        return service.list(authentication.getName());
    }

    @GetMapping("/formation-options")
    public List<OfferFormationOptionResponse> getFormationOptions(
            Authentication authentication
    ) {
        return service.getFormationOptions(
                authentication.getName()
        );
    }

    @GetMapping("/{offerId}")
    public OfferResponse get(
            @PathVariable UUID offerId,
            Authentication authentication
    ) {
        return service.get(
                offerId,
                authentication.getName()
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferResponse create(
            @Valid @RequestBody CreateOfferRequest request,
            Authentication authentication
    ) {
        return service.create(
                request,
                authentication.getName()
        );
    }

    @PutMapping("/{offerId}")
    public OfferResponse update(
            @PathVariable UUID offerId,
            @Valid @RequestBody UpdateOfferRequest request,
            Authentication authentication
    ) {
        return service.update(
                offerId,
                request,
                authentication.getName()
        );
    }
}