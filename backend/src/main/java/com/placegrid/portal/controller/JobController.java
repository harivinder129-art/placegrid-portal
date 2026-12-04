package com.placegrid.portal.controller;

import com.placegrid.portal.dto.JobDtos;
import com.placegrid.portal.security.SecurityUser;
import com.placegrid.portal.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ResponseEntity<List<JobDtos.JobResponse>> listJobs(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String jobType,
            @RequestParam(defaultValue = "false") boolean mine,
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(jobService.listJobs(status, search, jobType, mine, principal));
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobDtos.JobResponse> getJob(@PathVariable Long jobId) {
        return ResponseEntity.ok(jobService.getJob(jobId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<JobDtos.JobResponse> createJob(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody JobDtos.CreateJobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(principal, request));
    }

    @PutMapping("/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<JobDtos.JobResponse> updateJob(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long jobId,
            @Valid @RequestBody JobDtos.UpdateJobRequest request
    ) {
        return ResponseEntity.ok(jobService.updateJob(principal, jobId, request));
    }

    @GetMapping("/{jobId}/match-preview")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<JobDtos.MatchPreviewResponse> previewMatch(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(jobService.previewMatch(principal, jobId));
    }
}
