package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.JobStatus;
import com.placegrid.portal.domain.enums.JobType;
import com.placegrid.portal.domain.enums.WorkMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class JobDtos {
    private JobDtos() {}

    public record CreateJobRequest(
            @NotBlank String title,
            String companyName,
            @NotNull JobType jobType,
            @NotNull WorkMode workMode,
            @NotBlank String location,
            @DecimalMin("0.0") BigDecimal ctcMinLpa,
            @DecimalMin("0.0") BigDecimal ctcMaxLpa,
            @DecimalMin("0.0") BigDecimal minCgpa,
            @DecimalMin("0.0") BigDecimal minExperienceYears,
            List<String> eligibleDepartments,
            List<String> requiredSkills,
            List<String> preferredSkills,
            List<String> interviewRounds,
            @NotBlank String description,
            Instant applicationDeadline
    ) {}

    public record UpdateJobRequest(
            String title,
            JobType jobType,
            WorkMode workMode,
            String location,
            BigDecimal ctcMinLpa,
            BigDecimal ctcMaxLpa,
            BigDecimal minCgpa,
            BigDecimal minExperienceYears,
            List<String> eligibleDepartments,
            List<String> requiredSkills,
            List<String> preferredSkills,
            List<String> interviewRounds,
            String description,
            Instant applicationDeadline,
            JobStatus status
    ) {}

    public record JobResponse(
            Long id,
            Long recruiterId,
            String recruiterName,
            String title,
            String companyName,
            JobType jobType,
            WorkMode workMode,
            String location,
            BigDecimal ctcMinLpa,
            BigDecimal ctcMaxLpa,
            BigDecimal minCgpa,
            BigDecimal minExperienceYears,
            List<String> eligibleDepartments,
            List<String> requiredSkills,
            List<String> preferredSkills,
            List<String> interviewRounds,
            String description,
            Instant applicationDeadline,
            JobStatus status,
            long applicantCount,
            Instant createdAt
    ) {}

    public record MatchPreviewResponse(
            Long jobId,
            String jobTitle,
            int matchScore,
            boolean eligible,
            String eligibilityNotes,
            List<String> matchedSkills,
            List<String> missingRequiredSkills,
            List<String> matchedPreferredSkills
    ) {}
}
