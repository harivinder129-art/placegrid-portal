package com.placegrid.portal.controller;

import com.placegrid.portal.dto.OfferDtos;
import com.placegrid.portal.security.SecurityUser;
import com.placegrid.portal.service.OfferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/offers")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<OfferDtos.OfferResponse> extendOffer(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody OfferDtos.ExtendOfferRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.extendOffer(principal, request));
    }

    @PatchMapping("/{offerId}/respond")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<OfferDtos.OfferResponse> respond(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long offerId,
            @Valid @RequestBody OfferDtos.RespondOfferRequest request
    ) {
        return ResponseEntity.ok(offerService.respondToOffer(principal, offerId, request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<List<OfferDtos.OfferResponse>> getMyOffers(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(offerService.getMyOffers(principal));
    }

    @GetMapping("/recruiter")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<OfferDtos.OfferResponse>> getRecruiterOffers(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(offerService.getRecruiterOrAdminOffers(principal));
    }
}
