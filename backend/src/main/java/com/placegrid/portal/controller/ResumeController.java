package com.placegrid.portal.controller;

import com.placegrid.portal.dto.ResumeDtos;
import com.placegrid.portal.security.SecurityUser;
import com.placegrid.portal.service.ResumeService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ResumeDtos.ResumeResponse> uploadResume(
            @AuthenticationPrincipal SecurityUser principal,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeService.uploadAndParse(principal, file));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<List<ResumeDtos.ResumeResponse>> getMyResumes(
            @AuthenticationPrincipal SecurityUser principal
    ) {
        return ResponseEntity.ok(resumeService.getMyResumes(principal));
    }

    @GetMapping("/{resumeId}")
    public ResponseEntity<ResumeDtos.ResumeResponse> getResume(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long resumeId
    ) {
        return ResponseEntity.ok(resumeService.getResume(principal, resumeId));
    }

    @PutMapping("/{resumeId}/confirm-profile")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ResumeDtos.ResumeResponse> confirmProfile(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long resumeId,
            @Valid @RequestBody ResumeDtos.ConfirmParsedProfileRequest request
    ) {
        return ResponseEntity.ok(resumeService.confirmAndSyncProfile(principal, resumeId, request));
    }

    @PatchMapping("/{resumeId}/activate")
    @PreAuthorize("hasRole('CANDIDATE')")
    public ResponseEntity<ResumeDtos.ResumeResponse> activateResume(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long resumeId
    ) {
        return ResponseEntity.ok(resumeService.activateResume(principal, resumeId));
    }

    @GetMapping("/{resumeId}/download")
    public ResponseEntity<Resource> downloadResume(
            @AuthenticationPrincipal SecurityUser principal,
            @PathVariable Long resumeId
    ) {
        ResumeService.ResumeDownload dl = resumeService.downloadResume(principal, resumeId);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(dl.contentType());
        } catch (Exception ex) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(dl.filename()).build().toString())
                .body(dl.resource());
    }
}
