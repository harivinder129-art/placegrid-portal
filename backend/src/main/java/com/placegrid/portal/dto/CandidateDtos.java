package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.PlacementStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class CandidateDtos {
    private CandidateDtos() {}

    public record UpdateCandidateProfileRequest(
            String fullName,
            String phone,
            String department,
            String degree,
            @Min(2000) @Max(2035) Integer graduationYear,
            @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal cgpa,
            @DecimalMin("0.0") @DecimalMax("50.0") BigDecimal yearsOfExperience,
            List<String> skills,
            String headline,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String location
    ) {}

    public record CandidateProfileResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            String phone,
            String department,
            String degree,
            Integer graduationYear,
            BigDecimal cgpa,
            BigDecimal yearsOfExperience,
            List<String> skills,
            String headline,
            String linkedinUrl,
            String githubUrl,
            String portfolioUrl,
            String location,
            PlacementStatus placementStatus,
            Long activeResumeId,
            Instant updatedAt
    ) {}
}
