package com.placegrid.portal.controller;

import com.placegrid.portal.dto.ApplicationDtos;
import com.placegrid.portal.security.SecurityUser;
import com.placegrid.portal.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ApplicationDtos.ApplicationResponse> apply(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody ApplicationDtos.ApplyJobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.apply(principal, request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<List<ApplicationDtos.ApplicationResponse>> getMyApplications(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(applicationService.getMyApplications(principal));
    }

    @GetMapping("/recruiter")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<ApplicationDtos.ApplicationResponse>> getRecruiterApplications(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(applicationService.getRecruiterApplications(principal));
    }

    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<ApplicationDtos.ApplicationResponse>> getApplicationsForJob(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(applicationService.getApplicationsForJob(principal, jobId));
    }

    @PatchMapping("/{applicationId}/status")
    public ResponseEntity<ApplicationDtos.ApplicationResponse> updateStatus(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long applicationId,
            @Valid @RequestBody ApplicationDtos.UpdateApplicationStatusRequest request
    ) {
        return ResponseEntity.ok(applicationService.updateStatus(principal, applicationId, request));
    }
}
