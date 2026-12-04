package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ApplicationDtos {
    private ApplicationDtos() {}

    public record ApplyJobRequest(
            @NotNull Long jobId,
            Long resumeId
    ) {}

    public record UpdateApplicationStatusRequest(
            @NotNull ApplicationStatus status,
            String recruiterNotes
    ) {}

    public record ApplicationResponse(
            Long id,
            Long jobId,
            String jobTitle,
            String companyName,
            Long candidateId,
            String candidateName,
            String candidateEmail,
            String candidateDepartment,
            BigDecimal candidateCgpa,
            BigDecimal candidateExperienceYears,
            Long resumeId,
            String resumeFilename,
            ApplicationStatus status,
            int matchScore,
            List<String> matchedSkills,
            List<String> missingSkills,
            boolean eligibilityPassed,
            String eligibilityNotes,
            String recruiterNotes,
            Instant appliedAt,
            Instant updatedAt
    ) {}
}
