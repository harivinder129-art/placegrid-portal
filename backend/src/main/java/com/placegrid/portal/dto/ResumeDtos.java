package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.ParseStatus;
import com.placegrid.portal.parser.ParsedResumeResult;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ResumeDtos {
    private ResumeDtos() {}

    public record ResumeResponse(
            Long id,
            Long candidateId,
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            ParseStatus parseStatus,
            int parseConfidence,
            String parseError,
            Instant uploadedAt,
            boolean isActive,
            ParsedDetails parsedData
    ) {}

    public record ParsedDetails(
            String extractedName,
            String extractedEmail,
            String extractedPhone,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String summaryText,
            String rawTextPreview,
            List<String> skills,
            List<ParsedResumeResult.EducationEntry> education,
            List<ParsedResumeResult.ExperienceEntry> experience,
            List<ParsedResumeResult.ProjectEntry> projects,
            List<String> certifications,
            List<String> warnings,
            int estimatedExperienceMonths,
            BigDecimal detectedCgpa,
            Instant parsedAt
    ) {}

    public record ConfirmParsedProfileRequest(
            String phone,
            String department,
            String degree,
            Integer graduationYear,
            @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal cgpa,
            @DecimalMin("0.0") @DecimalMax("50.0") BigDecimal yearsOfExperience,
            List<String> skills,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String headline
    ) {}
}
