package com.placegrid.portal.parser;

import java.math.BigDecimal;
import java.util.List;

public record ParsedResumeResult(
        String extractedName,
        String extractedEmail,
        String extractedPhone,
        String linkedinUrl,
        String githubUrl,
        String portfolioUrl,
        String summaryText,
        String rawText,
        List<String> skills,
        List<EducationEntry> education,
        List<ExperienceEntry> experience,
        List<ProjectEntry> projects,
        List<String> certifications,
        List<String> warnings,
        int estimatedExperienceMonths,
        BigDecimal detectedCgpa,
        int parseConfidence
) {
    public record EducationEntry(
            String degree,
            String institution,
            String graduationYear,
            String score
    ) {}

    public record ExperienceEntry(
            String role,
            String company,
            String period,
            int durationMonths,
            List<String> highlights
    ) {}

    public record ProjectEntry(
            String title,
            String summary,
            List<String> technologies
    ) {}
}
