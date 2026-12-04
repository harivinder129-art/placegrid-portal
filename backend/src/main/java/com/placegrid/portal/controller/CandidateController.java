package com.placegrid.portal.controller;

import com.placegrid.portal.dto.CandidateDtos;
import com.placegrid.portal.security.SecurityUser;
import com.placegrid.portal.service.CandidateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

    private final CandidateService candidateService;

    public CandidateController(CandidateService candidateService) {
        this.candidateService = candidateService;
    }

    @GetMapping("/me/profile")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<CandidateDtos.CandidateProfileResponse> getMyProfile(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(candidateService.getMyProfile(principal));
    }

    @PutMapping("/me/profile")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<CandidateDtos.CandidateProfileResponse> updateMyProfile(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody CandidateDtos.UpdateCandidateProfileRequest request
    ) {
        return ResponseEntity.ok(candidateService.updateMyProfile(principal, request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<CandidateDtos.CandidateProfileResponse>> listCandidates(
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(candidateService.listCandidates(skill, department, search));
    }

    @GetMapping("/{candidateId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<CandidateDtos.CandidateProfileResponse> getCandidate(@PathVariable Long candidateId) {
        return ResponseEntity.ok(candidateService.getCandidateById(candidateId));
    }
}
