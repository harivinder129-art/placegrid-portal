package com.placegrid.portal.controller;

import com.placegrid.portal.domain.enums.InterviewMode;
import com.placegrid.portal.dto.InterviewDtos;
import com.placegrid.portal.security.SecurityUser;
import com.placegrid.portal.service.InterviewSchedulingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewSchedulingService interviewService;

    public InterviewController(InterviewSchedulingService interviewService) {
        this.interviewService = interviewService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<InterviewDtos.InterviewResponse> schedule(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody InterviewDtos.ScheduleInterviewRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.scheduleInterview(principal, request));
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<InterviewDtos.InterviewResponse>> batchSchedule(
            @AuthenticationPrincipal SecurityUser principal,
            @Valid @RequestBody InterviewDtos.BatchScheduleRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(interviewService.batchSchedule(principal, request));
    }

    @GetMapping("/availability")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<InterviewDtos.AvailabilityResponse> checkAvailability(
            @RequestParam Long applicationId,
            @RequestParam String interviewerEmail,
            @RequestParam(defaultValue = "VIRTUAL") InterviewMode mode,
            @RequestParam(required = false) String venue,
            @RequestParam Instant start,
            @RequestParam Instant end,
            @RequestParam(required = false) Long excludeInterviewId
    ) {
        return ResponseEntity.ok(interviewService.checkAvailability(
                applicationId, interviewerEmail, mode, venue, start, end, excludeInterviewId
        ));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<List<InterviewDtos.InterviewResponse>> getMyInterviews(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(interviewService.getMyInterviews(principal));
    }

    @GetMapping("/recruiter")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<InterviewDtos.InterviewResponse>> getRecruiterInterviews(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(interviewService.getRecruiterOrAdminInterviews(principal));
    }

    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<List<InterviewDtos.InterviewResponse>> getJobInterviews(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(interviewService.getJobInterviews(principal, jobId));
    }

    @PatchMapping("/{interviewId}/reschedule")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<InterviewDtos.InterviewResponse> reschedule(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long interviewId,
            @Valid @RequestBody InterviewDtos.RescheduleInterviewRequest request
    ) {
        return ResponseEntity.ok(interviewService.reschedule(principal, interviewId, request));
    }

    @PatchMapping("/{interviewId}/confirm")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<InterviewDtos.InterviewResponse> confirm(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long interviewId,
            @RequestBody(required = false) InterviewDtos.CandidateConfirmRequest request
    ) {
        return ResponseEntity.ok(interviewService.confirmByCandidate(principal, interviewId, request));
    }

    @PatchMapping("/{interviewId}/cancel")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<InterviewDtos.InterviewResponse> cancel(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long interviewId,
            @Valid @RequestBody InterviewDtos.CancelInterviewRequest request
    ) {
        return ResponseEntity.ok(interviewService.cancel(principal, interviewId, request));
    }

    @PostMapping("/{interviewId}/feedback")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<InterviewDtos.InterviewResponse> submitFeedback(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long interviewId,
            @Valid @RequestBody InterviewDtos.SubmitFeedbackRequest request
    ) {
        return ResponseEntity.ok(interviewService.submitFeedback(principal, interviewId, request));
    }
}
